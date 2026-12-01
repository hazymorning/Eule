from __future__ import annotations

from datetime import datetime, timedelta
from typing import TYPE_CHECKING, Any

from homeassistant.components.calendar import CalendarEntity, CalendarEvent
from homeassistant.util import dt as dt_util

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

# An event closer than this to midnight moves to tomorrow instead of crowding the end of the day.
LAST_START = timedelta(minutes=15)


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("calendar", async_add_entities, SimulatedCalendar)


class SimulatedCalendar(SimulatedEntity, CalendarEntity):
    """Events that start a set number of minutes after the moment the calendar is read, later the same day.

    Home Assistant reads the calendar again when its next event starts, so the event moves on and stays ahead.
    """

    def _events(self) -> list[CalendarEvent]:
        now = dt_util.now().replace(second=0, microsecond=0)
        last_start = dt_util.start_of_local_day() + timedelta(days=1) - LAST_START
        return [_event(spec, now, last_start) for spec in self.spec_options.get("events", [])]

    @property
    def event(self) -> CalendarEvent | None:
        return min(self._events(), key=lambda event: event.start_datetime_local, default=None)

    async def async_get_events(
        self, hass: HomeAssistant, start_date: datetime, end_date: datetime,
    ) -> list[CalendarEvent]:
        return [event for event in self._events() if event.start < end_date and event.end > start_date]


def _event(spec: dict[str, Any], now: datetime, last_start: datetime) -> CalendarEvent:
    start = now + timedelta(minutes=spec["in"])
    if start > last_start > now:
        start = last_start
    return CalendarEvent(
        start=start,
        end=start + timedelta(minutes=spec.get("duration", 60)),
        summary=spec["summary"],
        location=spec.get("location"),
    )
