from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.camera import Camera
from homeassistant.util import dt as dt_util

from . import pictures
from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("camera", async_add_entities, SimulatedCamera)


class SimulatedCamera(SimulatedEntity, Camera):
    """A camera whose still is drawn on request with the current time stamped in."""

    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        Camera.__init__(self)
        self.content_type = "image/jpeg"

    async def async_camera_image(
        self, width: int | None = None, height: int | None = None,
    ) -> bytes | None:
        stamp = dt_util.now().strftime("%Y-%m-%d %H:%M:%S")
        return await self.hass.async_add_executor_job(
            pictures.camera_still,
            self.spec_options.get("scene", "entrance"),
            stamp,
            self.spec_options.get("label", ""),
        )
