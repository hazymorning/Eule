from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.remote import RemoteEntity
from homeassistant.exceptions import ServiceValidationError

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from collections.abc import Iterable

    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

KEYS = ("up", "down", "left", "right", "select", "back", "home", "menu", "channel_up", "channel_down")


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("remote", async_add_entities, SimulatedRemote)


class SimulatedRemote(SimulatedEntity, RemoteEntity):
    """A TV's remote that takes the keys in KEYS and records the last one it received."""

    @property
    def is_on(self) -> bool:
        return self.values.get("on", True)

    @property
    def extra_state_attributes(self) -> dict[str, Any]:
        return {"last_command": self.values.get("last_command")}

    async def async_turn_on(self, **kwargs: Any) -> None:
        self.apply(on=True)

    async def async_turn_off(self, **kwargs: Any) -> None:
        self.apply(on=False)

    async def async_send_command(self, command: Iterable[str], **kwargs: Any) -> None:
        commands = list(command)
        if unknown := [key for key in commands if key not in KEYS]:
            raise ServiceValidationError(f"Unknown key {', '.join(unknown)}")
        self.apply(last_command=commands[-1])
