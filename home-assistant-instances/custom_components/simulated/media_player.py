from __future__ import annotations

import hashlib
from typing import TYPE_CHECKING, Any

from homeassistant.components.media_player import (
    MediaPlayerDeviceClass,
    MediaPlayerEntity,
    MediaPlayerEntityFeature,
    MediaPlayerState,
    MediaType,
)
from homeassistant.core import CALLBACK_TYPE, callback
from homeassistant.exceptions import HomeAssistantError
from homeassistant.helpers.event import async_call_later
from homeassistant.util import dt as dt_util

from . import pictures
from .entity import SimulatedEntity

if TYPE_CHECKING:
    from datetime import datetime

    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

FEATURES = {
    "play": MediaPlayerEntityFeature.PLAY,
    "pause": MediaPlayerEntityFeature.PAUSE,
    "stop": MediaPlayerEntityFeature.STOP,
    "next": MediaPlayerEntityFeature.NEXT_TRACK,
    "previous": MediaPlayerEntityFeature.PREVIOUS_TRACK,
    "volume": MediaPlayerEntityFeature.VOLUME_SET | MediaPlayerEntityFeature.VOLUME_STEP,
    "volume_set": MediaPlayerEntityFeature.VOLUME_SET,
    "seek": MediaPlayerEntityFeature.SEEK,
    "mute": MediaPlayerEntityFeature.VOLUME_MUTE,
    "power": MediaPlayerEntityFeature.TURN_ON | MediaPlayerEntityFeature.TURN_OFF,
    "source": MediaPlayerEntityFeature.SELECT_SOURCE,
    "shuffle": MediaPlayerEntityFeature.SHUFFLE_SET,
    "grouping": MediaPlayerEntityFeature.GROUPING,
}
DEFAULT_FEATURES = ["play", "pause", "stop", "next", "previous", "volume", "mute", "power"]

# How long after a join or unjoin the speakers report their new group, as a topology event would.
REGROUP_DELAY = 0.5


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("media_player", async_add_entities, SimulatedMediaPlayer)


class SimulatedMediaPlayer(SimulatedEntity, MediaPlayerEntity):
    """A player stepping through the tracks in its options; artwork is drawn locally.

    While it plays, its position moves on from where it was reported, and at the end of a track the next one starts,
    the first after the last. "volume_set" sets the volume without steps of the player's own, as some speakers do.

    Players that support grouping keep their group in the value "group" (unique ids, leader first) and group as Sonos
    speakers do: every member reports the whole group, the leader first, and plays what the leader plays; a playback
    command to any of them goes to the leader, while each keeps its own volume. A join makes the target lead the
    players it names, each leaving its own group, and a target that follows another leaves that group first; an
    unjoin takes the player out alone. The players report their new group a moment after the call, as after a
    topology event, and a group reported through simulated.report regroups them at once, as if changed elsewhere.
    """

    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = MediaPlayerDeviceClass(device_class)
        features = MediaPlayerEntityFeature(0)
        for name in self.spec_options.get("features", DEFAULT_FEATURES):
            features |= FEATURES[name]
        self._attr_supported_features = features
        self._attr_source_list = self.spec_options.get("sources")
        self._attr_media_content_type = self.spec_options.get("content_type", MediaType.MUSIC)
        self._tracks: list[dict[str, Any]] = self.spec_options.get("tracks", [])
        self._track_end: CALLBACK_TYPE | None = None

    async def async_added_to_hass(self) -> None:
        await super().async_added_to_hass()
        # A player that plays from its first start plays from that moment.
        if self.values.get("state") == MediaPlayerState.PLAYING and "position_at" not in self.values:
            self.values["position_at"] = dt_util.utcnow().isoformat()
        self.follow_track()
        # A group mate loaded earlier wrote its members, and followed its track, while this player stood in for itself.
        for unique_id in self._group:
            if (mate := self.player(unique_id)) is not self:
                mate.async_write_ha_state()
                mate.follow_track()

    async def async_will_remove_from_hass(self) -> None:
        self._end_follow()
        await super().async_will_remove_from_hass()

    @property
    def _group(self) -> list[str]:
        return self.values.get("group") or [self.unique_id]

    def player(self, unique_id: str) -> SimulatedMediaPlayer:
        player = self.simulation.loaded(unique_id)
        return player if isinstance(player, SimulatedMediaPlayer) else self

    @property
    def leader(self) -> SimulatedMediaPlayer:
        return self.player(self._group[0])

    @property
    def playback(self) -> dict[str, Any]:
        return self.leader.values

    @property
    def group_members(self) -> list[str] | None:
        if MediaPlayerEntityFeature.GROUPING not in self.supported_features:
            return None
        return [self.player(unique_id).entity_id for unique_id in self._group]

    @property
    def _track(self) -> dict[str, Any]:
        tracks = self.leader.tracks
        if not tracks:
            return {}
        return tracks[self.playback.get("track", 0) % len(tracks)]

    @property
    def tracks(self) -> list[dict[str, Any]]:
        return self._tracks

    @property
    def _playing_something(self) -> bool:
        return self.state in (MediaPlayerState.PLAYING, MediaPlayerState.PAUSED)

    @property
    def state(self) -> MediaPlayerState:
        return MediaPlayerState(self.playback.get("state", MediaPlayerState.IDLE))

    @property
    def volume_level(self) -> float | None:
        return self.values.get("volume", 0.3)

    @property
    def is_volume_muted(self) -> bool:
        return self.values.get("muted", False)

    @property
    def source(self) -> str | None:
        return self.values.get("source")

    @property
    def shuffle(self) -> bool | None:
        return self.values.get("shuffle", False)

    @property
    def app_name(self) -> str | None:
        return self.values.get("app_name") if self.state != MediaPlayerState.OFF else None

    @property
    def media_title(self) -> str | None:
        return self._track.get("title") if self._playing_something else None

    @property
    def media_artist(self) -> str | None:
        return self._track.get("artist") if self._playing_something else None

    @property
    def media_album_name(self) -> str | None:
        return self._track.get("album") if self._playing_something else None

    @property
    def media_duration(self) -> int | None:
        return self._track.get("duration") if self._playing_something else None

    @property
    def media_position(self) -> int | None:
        return self.playback.get("position", 0) if self._playing_something else None

    @property
    def media_position_updated_at(self) -> datetime | None:
        if not self._playing_something or "position_at" not in self.playback:
            return None
        return dt_util.parse_datetime(self.playback["position_at"])

    @property
    def media_image_hash(self) -> str | None:
        if not self._playing_something or not self._track:
            return None
        key = f"{self._track.get('title')}|{self._track.get('artist')}"
        return hashlib.sha256(key.encode()).hexdigest()[:16]

    async def async_get_media_image(self) -> tuple[bytes | None, str | None]:
        if not self._track:
            return None, None
        image = await self.hass.async_add_executor_job(
            pictures.cover_art, self._track.get("title", ""), self._track.get("artist", ""),
        )
        return image, "image/jpeg"

    def _position_now(self) -> int:
        position = self.playback.get("position", 0)
        if self.state == MediaPlayerState.PLAYING and "position_at" in self.playback:
            since = dt_util.utcnow() - dt_util.parse_datetime(self.playback["position_at"])
            position += int(since.total_seconds())
        duration = self._track.get("duration")
        return min(position, duration) if duration else position

    def _set_playback(self, **values: Any) -> None:
        self.playback.update(values)
        self._write_group(self._group)

    def follow_track(self) -> None:
        """Start the next track when this one ends, while this player leads and plays."""
        self._end_follow()
        duration = self._track.get("duration")
        if self.leader is not self or self.state != MediaPlayerState.PLAYING or not duration:
            return
        remaining = max(duration - self._position_now(), 0)
        self._track_end = async_call_later(self.hass, remaining, callback(lambda _: self._next_track()))

    def _end_follow(self) -> None:
        if self._track_end is not None:
            self._track_end()
            self._track_end = None

    def _next_track(self) -> None:
        self._track_end = None
        self._play(track=self.playback.get("track", 0) + 1, position=0)

    def _write_group(self, group: list[str]) -> None:
        for unique_id in group:
            player = self.player(unique_id)
            player.async_write_ha_state()
            player.follow_track()

    def _play(self, **values: Any) -> None:
        self._set_playback(state=MediaPlayerState.PLAYING.value, position_at=dt_util.utcnow().isoformat(), **values)

    async def async_turn_on(self) -> None:
        self._set_playback(state=self.spec_options.get("on_state", MediaPlayerState.IDLE.value))

    async def async_turn_off(self) -> None:
        self._set_playback(state=MediaPlayerState.OFF.value)

    async def async_media_play(self) -> None:
        self._play()

    async def async_media_pause(self) -> None:
        self._set_playback(state=MediaPlayerState.PAUSED.value, position=self._position_now())

    async def async_media_stop(self) -> None:
        self._set_playback(state=MediaPlayerState.IDLE.value, position=0)

    async def async_media_next_track(self) -> None:
        self._play(track=self.playback.get("track", 0) + 1, position=0)

    async def async_media_previous_track(self) -> None:
        self._play(track=max(self.playback.get("track", 0) - 1, 0), position=0)

    async def async_media_seek(self, position: float) -> None:
        self._set_playback(position=round(position), position_at=dt_util.utcnow().isoformat())

    async def async_join_players(self, group_members: list[str]) -> None:
        joining = []
        for entity_id in group_members:
            player = self.simulation.entity(entity_id)
            if not isinstance(player, SimulatedMediaPlayer) or player.group_members is None:
                raise HomeAssistantError(f"{entity_id} cannot play in a group")
            joining.append(player.unique_id)
        async_call_later(self.hass, REGROUP_DELAY, callback(lambda _: self.lead(joining)))

    async def async_unjoin_player(self) -> None:
        async_call_later(self.hass, REGROUP_DELAY, callback(lambda _: self.leave_group()))

    def report(self, values: dict[str, Any]) -> None:
        values = dict(values)
        if "group" in values:
            group = values.pop("group") or [self.unique_id]
            if len(group) > 1:
                self.player(group[0]).lead(group[1:])
            else:
                self.leave_group()
        if values:
            if values.get("state") == MediaPlayerState.PLAYING and "position_at" not in values:
                values["position_at"] = dt_util.utcnow().isoformat()
            super().report(values)
            self.follow_track()

    def lead(self, joining: list[str]) -> None:
        """Lead the given players, each leaving its own group; a player that follows another leaves that group first."""
        if self._group[0] != self.unique_id:
            self.leave_group()
        for unique_id in joining:
            if unique_id not in self._group:
                self.player(unique_id).leave_group()
        group = list(dict.fromkeys([*self._group, *joining]))
        for unique_id in group:
            self.player(unique_id).values["group"] = group
        self._write_group(group)

    def leave_group(self) -> None:
        """Leave the group stopped; when the leader leaves, the next member carries on with its playback."""
        group = self._group
        rest = [unique_id for unique_id in group if unique_id != self.unique_id]
        if not rest:
            return
        if group[0] == self.unique_id:
            self.player(rest[0]).values.update(
                {key: self.values[key] for key in ("state", "track", "position", "position_at") if key in self.values},
            )
        for unique_id in rest:
            self.player(unique_id).values["group"] = rest if len(rest) > 1 else []
        self.values.update(group=[], state=MediaPlayerState.IDLE.value, position=0)
        self._write_group(group)

    async def async_set_volume_level(self, volume: float) -> None:
        self.apply(volume=round(volume, 2))

    async def async_mute_volume(self, mute: bool) -> None:
        self.apply(muted=mute)

    async def async_select_source(self, source: str) -> None:
        self.apply(source=source)

    async def async_set_shuffle(self, shuffle: bool) -> None:
        self.apply(shuffle=shuffle)
