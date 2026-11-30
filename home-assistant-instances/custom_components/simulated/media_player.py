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
    "mute": MediaPlayerEntityFeature.VOLUME_MUTE,
    "power": MediaPlayerEntityFeature.TURN_ON | MediaPlayerEntityFeature.TURN_OFF,
    "source": MediaPlayerEntityFeature.SELECT_SOURCE,
    "shuffle": MediaPlayerEntityFeature.SHUFFLE_SET,
}
DEFAULT_FEATURES = ["play", "pause", "stop", "next", "previous", "volume", "mute", "power"]


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("media_player", async_add_entities, SimulatedMediaPlayer)


class SimulatedMediaPlayer(SimulatedEntity, MediaPlayerEntity):
    """A player stepping through the tracks in its options; artwork is drawn locally."""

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

    @property
    def _track(self) -> dict[str, Any]:
        if not self._tracks:
            return {}
        return self._tracks[self.values.get("track", 0) % len(self._tracks)]

    @property
    def _playing_something(self) -> bool:
        return self.state in (MediaPlayerState.PLAYING, MediaPlayerState.PAUSED)

    @property
    def state(self) -> MediaPlayerState:
        return MediaPlayerState(self.values.get("state", MediaPlayerState.IDLE))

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
        return self.values.get("position", 0) if self._playing_something else None

    @property
    def media_position_updated_at(self) -> datetime | None:
        if not self._playing_something or "position_at" not in self.values:
            return None
        return dt_util.parse_datetime(self.values["position_at"])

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
        position = self.values.get("position", 0)
        if self.state == MediaPlayerState.PLAYING and "position_at" in self.values:
            since = dt_util.utcnow() - dt_util.parse_datetime(self.values["position_at"])
            position += int(since.total_seconds())
        duration = self._track.get("duration")
        return min(position, duration) if duration else position

    def _play(self, **values: Any) -> None:
        self.apply(state=MediaPlayerState.PLAYING.value, position_at=dt_util.utcnow().isoformat(), **values)

    async def async_turn_on(self) -> None:
        self.apply(state=self.spec_options.get("on_state", MediaPlayerState.IDLE.value))

    async def async_turn_off(self) -> None:
        self.apply(state=MediaPlayerState.OFF.value)

    async def async_media_play(self) -> None:
        self._play()

    async def async_media_pause(self) -> None:
        self.apply(state=MediaPlayerState.PAUSED.value, position=self._position_now())

    async def async_media_stop(self) -> None:
        self.apply(state=MediaPlayerState.IDLE.value, position=0)

    async def async_media_next_track(self) -> None:
        self._play(track=self.values.get("track", 0) + 1, position=0)

    async def async_media_previous_track(self) -> None:
        self._play(track=max(self.values.get("track", 0) - 1, 0), position=0)

    async def async_set_volume_level(self, volume: float) -> None:
        self.apply(volume=round(volume, 2))

    async def async_mute_volume(self, mute: bool) -> None:
        self.apply(muted=mute)

    async def async_select_source(self, source: str) -> None:
        self.apply(source=source)

    async def async_set_shuffle(self, shuffle: bool) -> None:
        self.apply(shuffle=shuffle)
