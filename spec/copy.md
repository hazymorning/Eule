# Copy

Pass 2 with the round-0 and round-1 revisions (marked "round 0" and "round 1"). Every user-facing string, English (British, `values/strings.xml`) and German (`values-de/strings.xml`).

## Rules
- Keys follow the glossary: `<scope>_<element>[_<variant>]`, lowercase snake_case; scopes `app`, `connect`, `proposal`, `home`, `status`, `room`, `all_rooms`, `card`, `sheet`, `edit`, `weather`, `connection`, `settings`, `update`. A key names its slot, never the words. Content descriptions end in `_description`; custom TalkBack actions end in `_action`. Arguments are positional (`%1$s`, `%1$d`).
- Plurals are `<plurals>` with `one` and `other` (German has the same two). In the tables they are written `one | other`.
- Short, concrete, calm. No exclamation marks, no marketing words, no explaining the obvious. Sentence case. A full stop only where a line is a sentence of its own (sheet prose, error lines); never on names, buttons, states or headings.
- German is written as German, not translated: informal "du", German word order, German quotation marks „…“, no anglicisms where a plain German word exists, except "Update" (the glossary's choice).
- The glossary's words name its concepts in copy too. The copy never says: dashboard, tile (English), widget, entity, device for the phone, offline for unavailable, press, click, status (except the status line), smart, seamless, effortless.
- Names (of rooms, devices, the home) come from Home Assistant or the user and are inserted as they are. The app never changes their case.
- Spacing and signs in numbers follow foundations 10. U+00A0 is written here as "⍽" where it matters; in the resources it is ` `. "·" is U+00B7 with a normal space each side.
- `app_name` is the product's name and lives only there (glossary). It is `translatable="false"`.
- Which module defines a key: components 0.6 (round 0). Each key is defined in exactly one module.

## app
| Key | English | German |
|---|---|---|
| `app_name` | Zuhause | (not translated) |
| `app_back_description` | Back | Zurück |
| `app_close_description` | Close | Schließen |
| `app_clear_description` | Clear | Leeren |
| `app_ok` | OK | OK |
| `app_cancel` | Cancel | Abbrechen |
| `app_try_again` | Try again | Noch einmal versuchen |
| `app_parts` | %1$s · %2$s | %1$s · %2$s |
| `app_dismiss_action` | Dismiss | Schließen |

## connect
| Key | English | German |
|---|---|---|
| `connect_tagline` | Your home, from Home Assistant. | Dein Zuhause aus Home Assistant. |
| `connect_looking` | Looking for Home Assistant | Suche nach Home Assistant |
| `connect_found` | Found on this network | In diesem Netz gefunden |
| `connect_found_none` | No Home Assistant found on this network | Kein Home Assistant in diesem Netz gefunden |
| `connect_no_network` | No network | Kein Netz |
| `connect_no_network_body` | Connect the phone to your home network or enter an address. | Verbinde das Handy mit deinem Heimnetz oder gib eine Adresse ein. |
| `connect_to_home` | Connect to %1$s | Mit %1$s verbinden |
| `connect_enter_address` | Enter an address | Adresse eingeben |
| `connect_address` | Address | Adresse |
| `connect_address_placeholder` | homeassistant.local:8123 | homeassistant.local:8123 (`translatable="false"`) |
| `connect_connect` | Connect | Verbinden |
| `connect_back_to_search` | Back to search | Zurück zur Suche |
| `connect_error_no_answer` | Nothing answers at this address. | Unter dieser Adresse antwortet nichts. |
| `connect_error_not_home_assistant` | This is not a Home Assistant. | Das ist kein Home Assistant. |
| `connect_error_use_https` | Use https for addresses outside your home network. | Für Adressen außerhalb deines Heimnetzes brauchst du https. |
| `connect_error_certificate` | The certificate of this address is not valid. | Das Zertifikat dieser Adresse ist ungültig. |
| `connect_cleartext` | Unencrypted. Allowed on your home network only. | Unverschlüsselt. Nur in deinem Heimnetz erlaubt. |
| `connect_sign_in_heading` | Sign in to %1$s | Bei %1$s anmelden |
| `connect_sign_in_body` | Home Assistant's sign-in is open in your browser. | Die Anmeldung von Home Assistant ist in deinem Browser offen. |
| `connect_sign_in_open_again` | Open sign-in again | Anmeldung wieder öffnen |
| `connect_sign_in_failed` | Sign-in did not finish. Try again. | Die Anmeldung ist nicht fertig geworden. Versuch es noch einmal. |
| `connect_sign_in_again` | Sign in again to continue. | Melde dich wieder an, um weiterzumachen. |
| `connect_step_rooms` | Reading rooms | Räume werden gelesen |
| `connect_step_devices` | Reading devices | Geräte werden gelesen |
| `connect_step_arranging` | Arranging Home | Zuhause wird eingerichtet |
| `connect_step_done_description` | %1$s, done | %1$s, erledigt |
| `connect_first_load_failed` | Home Assistant stopped answering. Try again. | Home Assistant antwortet nicht mehr. Versuch es noch einmal. |
| `connect_server_description` | %1$s at %2$s | %1$s unter %2$s |
| `connect_selected_description` | selected | ausgewählt |

## proposal
| Key | English | German |
|---|---|---|
| `proposal_heading` | Rooms for %1$s | Räume für %1$s |
| `proposal_body` | Proposed from your device names. You can change them later. | Vorgeschlagen nach deinen Gerätenamen. Du kannst sie später ändern. |
| `proposal_devices` (plurals) | 1 device: %2$s \| %1$d devices: %2$s | 1 Gerät: %2$s \| %1$d Geräte: %2$s |
| `proposal_names_two` | %1$s and %2$s | %1$s und %2$s |
| `proposal_names_more` (plurals) | %1$s and %2$d more \| %1$s and %2$d more | %1$s und %2$d weiteres \| %1$s und %2$d weitere |
| `proposal_more_room` (plurals) | 1 device that fits no room \| %d devices that fit no room | 1 Gerät, das in keinen Raum passt \| %d Geräte, die in keinen Raum passen |
| `proposal_use` | Use these rooms | Diese Räume übernehmen |
| `proposal_skip` | Skip | Überspringen |

## home
| Key | English | German |
|---|---|---|
| `home_greeting_morning` | Good morning | Guten Morgen |
| `home_greeting_afternoon` | Good afternoon | Guten Tag |
| `home_greeting_evening` | Good evening | Guten Abend |
| `home_greeting_night` | Good night | Gute Nacht |
| `home_favourites` | Favourites | Favoriten |
| `home_rooms` | Rooms | Räume |
| `home_all_rooms` | All rooms | Alle Räume |
| `home_hint` | Touch and hold here to change things. | Hier gedrückt halten, um etwas zu ändern. |
| `home_empty_heading` | Nothing to show yet | Noch nichts zu zeigen |
| `home_empty_body` | Home Assistant has no lights, switches or other devices this app shows. | Home Assistant hat keine Lampen, Schalter oder anderen Geräte, die diese App zeigt. |
| `home_error_heading` | Can't reach %1$s | %1$s ist nicht erreichbar |
| `home_error_body` | Home Assistant did not answer. The app keeps trying. | Home Assistant hat nicht geantwortet. Die App versucht es weiter. |
| `home_settings` | Settings | Einstellungen |

## status
| Key | English | German |
|---|---|---|
| `status_quiet` | All quiet | Alles ruhig |
| `status_water_one` | %1$s: water detected | %1$s: Wasser erkannt |
| `status_water_many` (plurals) | Water detected in 1 place \| Water detected in %d places | An 1 Stelle Wasser erkannt \| An %d Stellen Wasser erkannt |
| `status_smoke_one` | %1$s: smoke detected | %1$s: Rauch erkannt |
| `status_smoke_many` (plurals) | Smoke detected in 1 place \| Smoke detected in %d places | An 1 Stelle Rauch erkannt \| An %d Stellen Rauch erkannt |
| `status_gas_one` | %1$s: gas detected | %1$s: Gas erkannt |
| `status_gas_many` (plurals) | Gas detected in 1 place \| Gas detected in %d places | An 1 Stelle Gas erkannt \| An %d Stellen Gas erkannt |
| `status_jammed_one` | %1$s is jammed | %1$s klemmt |
| `status_jammed_many` (plurals) | 1 lock jammed \| %d locks jammed | 1 Schloss klemmt \| %d Schlösser klemmen |
| `status_unlocked_one` | %1$s unlocked | %1$s aufgeschlossen |
| `status_unlocked_many` (plurals) | 1 lock unlocked \| %d locks unlocked | 1 Schloss aufgeschlossen \| %d Schlösser aufgeschlossen |
| `status_open_one` | %1$s open | %1$s offen |
| `status_open_door_and_windows` (plurals, by windows) | %1$s and %2$d window open \| %1$s and %2$d windows open | %1$s und %2$d Fenster offen \| %1$s und %2$d Fenster offen |
| `status_open_doors` (plurals) | 1 door open \| %d doors open | 1 Tür offen \| %d Türen offen |
| `status_open_windows` (plurals) | 1 window open \| %d windows open | 1 Fenster offen \| %d Fenster offen |
| `status_open_doors_and_windows` | %1$s and %2$s open | %1$s und %2$s offen |
| `status_count_doors` (plurals) | 1 door \| %d doors | 1 Tür \| %d Türen |
| `status_count_windows` (plurals) | 1 window \| %d windows | 1 Fenster \| %d Fenster |
| `status_lights_on` (plurals) | 1 light on \| %d lights on | 1 Licht an \| %d Lichter an |
| `status_more` (plurals) | And 1 more \| And %d more | Und noch 1 \| Und noch %d |
| `status_part_description` | %1$s. Shows them. | %1$s. Zeigt sie. |

Examples: "Patio Door and 1 window open" / „Terrassentür und 1 Fenster offen“; "2 doors and 3 windows open" / „2 Türen und 3 Fenster offen“.

## room
| Key | English | German |
|---|---|---|
| `room_more_name` | More | Weitere |
| `room_light_name` | Lights | Licht |
| `room_lights_on` (plurals) | 1 light on \| %d lights on | 1 Licht an \| %d Lichter an |
| `room_lights_off` | Lights off | Licht aus |
| `room_light_off` | Light off | Licht aus |
| `room_lights_of_on` | %1$d of %2$d on | %1$d von %2$d an |
| `room_lights_not_reachable` | Lights not reachable | Licht nicht erreichbar |
| `room_lights_error` | Lights didn't respond | Licht reagiert nicht |
| `room_humidity` | %1$s humidity | %1$s Luftfeuchte |
| `room_group_light` | Lights | Licht |
| `room_group_scene` | Scenes | Szenen |
| `room_group_climate` | Heating | Heizung |
| `room_group_cover` | Blinds | Rollos |
| `room_group_media` | Music and TV | Musik und TV |
| `room_group_other` | Devices | Geräte |
| `room_group_safety` | Safety | Sicherheit |
| `room_empty_heading` | No cards yet | Noch keine Kacheln |
| `room_empty_body` | Add the lights and devices that belong in this room. | Füge die Lampen und Geräte hinzu, die in diesen Raum gehören. |
| `room_card_description` | %1$s, %2$s. Opens the room. | %1$s, %2$s. Öffnet den Raum. |
| `room_card_description_name_only` | %1$s. Opens the room. | %1$s. Öffnet den Raum. |
| `room_light_description` | Lights in %1$s, %2$s | Licht in %1$s, %2$s |

Room-word classes (`decisions/layout-heuristics.md` §8.5): the name of each class is `room_word_<classId>_name`, used for proposed rooms, for More's room-word groups and for rooms made from them. The words and stems (`room_word_<classId>_words`, `_stems`) and the left-out words (`card_left_out_words`, `card_left_out_phrases`) are data owned by that decision and listed there; they are not shown.

| classId | English | German |
|---|---|---|
| living | Living Room | Wohnzimmer |
| kitchen | Kitchen | Küche |
| dining | Dining Room | Esszimmer |
| bedroom | Bedroom | Schlafzimmer |
| kids | Kids Room | Kinderzimmer |
| bath | Bathroom | Bad |
| hallway | Hallway | Flur |
| stairs | Stairs | Treppenhaus |
| office | Office | Arbeitszimmer |
| basement | Basement | Keller |
| utility | Utility Room | Hauswirtschaftsraum |
| garage | Garage | Garage |
| garden | Garden | Garten |
| terrace | Terrace | Terrasse |
| balcony | Balcony | Balkon |
| guest | Guest Room | Gästezimmer |
| attic | Attic | Dachboden |

## all_rooms
| Key | English | German |
|---|---|---|
| `all_rooms_heading` | All rooms | Alle Räume |
| `all_rooms_other` | Other rooms | Andere Räume |

## card
States, pending lines, errors.

| Key | English | German |
|---|---|---|
| `card_on` | On | An |
| `card_off` | Off | Aus |
| `card_unknown` | Unknown | Unbekannt |
| `card_unavailable` | Not reachable | Nicht erreichbar |
| `card_not_connected` | Not connected | Keine Verbindung |
| `card_error` | Didn't respond | Reagiert nicht |
| `card_error_light` | Light didn't respond | Lampe reagiert nicht |
| `card_switching_on` | Switching on | Schaltet ein |
| `card_switching_off` | Switching off | Schaltet aus |
| `card_on_power` | On · %1$s | An · %1$s |
| `card_climate_heating` | Heating to %1$s | Heizt auf %1$s |
| `card_climate_cooling` | Cooling to %1$s | Kühlt auf %1$s |
| `card_climate_set` | Set to %1$s | Auf %1$s eingestellt |
| `card_climate_drying` | Drying | Entfeuchtet |
| `card_climate_fan` | Fan | Lüftet |
| `card_climate_heating_short` | Heating | Heizt |
| `card_climate_cooling_short` | Cooling | Kühlt |
| `card_climate_set_short` | Set | Eingestellt |
| `card_climate_range` | %1$s–%2$s | %1$s–%2$s |
| `card_cover_open` | Open | Offen |
| `card_cover_closed` | Closed | Geschlossen |
| `card_cover_percent_open` | %1$s open | %1$s offen |
| `card_cover_opening` | Opening | Öffnet |
| `card_cover_closing` | Closing | Schließt |
| `card_cover_stopping` | Stopping | Hält an |
| `card_media_paused` | Paused | Pausiert |
| `card_media_idle` | Nothing playing | Es läuft nichts |
| `card_media_pausing` | Pausing | Wird pausiert |
| `card_media_starting` | Starting | Startet |
| `card_media_artist_source` | %1$s · %2$s | %1$s · %2$s |
| `card_scene_done` | Done | Erledigt |
| `card_scene_running` | Running | Läuft |
| `card_scene_starting` | Starting | Startet |
| `card_detector_open` | Open | Offen |
| `card_detector_closed` | Closed | Geschlossen |
| `card_detector_motion` | Detected | Bewegung |
| `card_detector_no_motion` | No motion | Keine Bewegung |
| `card_detector_dry` | Dry | Trocken |
| `card_detector_water` | Water detected | Wasser erkannt |
| `card_detector_no_smoke` | No smoke | Kein Rauch |
| `card_detector_smoke` | Smoke detected | Rauch erkannt |
| `card_detector_no_gas` | No gas | Kein Gas |
| `card_detector_gas` | Gas detected | Gas erkannt |
| `card_detector_no_carbon_monoxide` | No carbon monoxide | Kein Kohlenmonoxid |
| `card_detector_carbon_monoxide` | Carbon monoxide detected | Kohlenmonoxid erkannt |
| `card_lock_locked` | Locked | Abgeschlossen |
| `card_lock_unlocked` | Unlocked | Aufgeschlossen |
| `card_lock_open` | Open | Offen |
| `card_lock_hold_unlock` | Hold to unlock | Zum Aufschließen halten |
| `card_lock_hold_lock` | Hold to lock | Zum Abschließen halten |
| `card_hold_open` | Hold to open | Zum Öffnen halten |
| `card_hold_close` | Hold to close | Zum Schließen halten |
| `card_lock_keep_holding` | Keep holding | Weiter halten |
| `card_lock_locking` | Locking | Schließt ab |
| `card_lock_unlocking` | Unlocking | Schließt auf |
| `card_lock_jammed` | Jammed | Klemmt |
| `card_camera_still` | Still · %1$s | Standbild · %1$s |
| `card_camera_refreshing` | Refreshing | Wird aktualisiert |
| `card_camera_not_loaded` | Still not loaded | Standbild nicht geladen |
| `card_generic_idle` | Idle | Bereit |
| `card_generic_paused` | Paused | Pausiert |
| `card_generic_running` | Running | Läuft |
| `card_generic_cleaning` | Cleaning | Saugt |
| `card_generic_docked` | Docked | In der Station |
| `card_generic_returning` | Returning | Fährt zurück |
| `card_generic_needs_help` | Needs help | Braucht Hilfe |
| `card_generic_standby` | Standby | Standby |
| `card_generic_mowing` | Mowing | Mäht |
| `card_generic_disarmed` | Disarmed | Unscharf |
| `card_generic_armed_home` | Armed at home | Scharf, zu Hause |
| `card_generic_armed_away` | Armed away | Scharf, abwesend |
| `card_generic_armed_night` | Armed for the night | Scharf für die Nacht |
| `card_generic_armed_vacation` | Armed for holiday | Scharf für den Urlaub |
| `card_generic_armed_custom` | Armed | Scharf |
| `card_generic_arming` | Arming | Wird scharf geschaltet |
| `card_generic_disarming` | Disarming | Wird unscharf geschaltet |
| `card_generic_alarm_pending` | Alarm about to sound | Alarm gleich |
| `card_generic_triggered` | Alarm triggered | Alarm ausgelöst |
| `card_generic_eco` | Eco | Eco |
| `card_generic_electric` | Electric | Elektrisch |
| `card_generic_gas` | Gas | Gas |
| `card_generic_heat_pump` | Heat pump | Wärmepumpe |
| `card_generic_high_demand` | High demand | Hoher Bedarf |
| `card_generic_performance` | Performance | Leistung |

**Generic states (round 1).** Every fixed state of a Generic domain has a key, so a German phone never shows an English raw state (brief 5: German written as German). Home Assistant's state → key: fan, humidifier, remote, siren `on`/`off` → `card_on`/`card_off`; vacuum `cleaning`, `docked`, `idle`, `paused`, `returning`, `error` → `card_generic_cleaning`, `_docked`, `_idle`, `_paused`, `_returning`, `_needs_help`; lawn mower `mowing`, `docked`, `paused`, `returning`, `error` → `card_generic_mowing`, `_docked`, `_paused`, `_returning`, `_needs_help`; alarm panel `disarmed`, `armed_home`, `armed_away`, `armed_night`, `armed_vacation`, `armed_custom_bypass`, `arming`, `disarming`, `pending`, `triggered` → the `card_generic_` keys of the same name (`pending` → `_alarm_pending`, `armed_custom_bypass` → `_armed_custom`); water heater operation `off`, `eco`, `electric`, `gas`, `heat_pump`, `high_demand`, `performance` → `card_off` and the `card_generic_` keys of the same name; `unknown` → `card_unknown`. A select's option and a number's value are the user's data: shown as Home Assistant sends them (a number formatted by foundations 10, with its unit). A button has no state line (its state is the time it was last pressed). Any state not named here (a new one Home Assistant adds) is shown as sent; the phase 4 copy pass checks the list against Home Assistant's current domains. German drafts as P3.

TalkBack:

| Key | English | German |
|---|---|---|
| `card_description` | %1$s, %2$s | %1$s, %2$s |
| `card_description_room` | %1$s, %2$s, %3$s | %1$s, %2$s, %3$s |
| `card_degrees_description` | %1$s degrees | %1$s Grad |
| `card_media_playing_description` | playing %1$s by %2$s | spielt %1$s von %2$s |
| `card_camera_description` | still from %1$s | Standbild von %1$s |
| `card_scene_description` | %1$s, scene | %1$s, Szene |
| `card_details_action` | Details | Details |
| `card_brighter_action` | Brighter | Heller |
| `card_dimmer_action` | Dimmer | Dunkler |
| `card_warmer_action` | Warmer | Wärmer |
| `card_cooler_action` | Cooler | Kühler |
| `card_open_action` | Open | Öffnen |
| `card_close_action` | Close | Schließen |
| `card_stop_action` | Stop | Stopp |
| `card_play_action` | Play | Abspielen |
| `card_pause_action` | Pause | Pausieren |
| `card_run_action` | Run | Ausführen |
| `card_unlock_action` | Unlock | Aufschließen |
| `card_lock_action` | Lock | Abschließen |

## sheet
| Key | English | German |
|---|---|---|
| `sheet_brightness` | Brightness | Helligkeit |
| `sheet_white` | White | Weiß |
| `sheet_colour` | Colour | Farbe |
| `sheet_white_candle` | Candle | Kerze |
| `sheet_white_warm` | Warm | Warm |
| `sheet_white_soft` | Soft | Sanft |
| `sheet_white_neutral` | Neutral | Neutral |
| `sheet_white_daylight` | Daylight | Tageslicht |
| `sheet_colour_red` | Red | Rot |
| `sheet_colour_yellow` | Yellow | Gelb |
| `sheet_colour_green` | Green | Grün |
| `sheet_colour_blue` | Blue | Blau |
| `sheet_colour_violet` | Violet | Violett |
| `sheet_climate_now` | Now %1$s · %2$s | Jetzt %1$s · %2$s |
| `sheet_climate_now_only` | Now %1$s | Jetzt %1$s |
| `sheet_climate_warmer` | Warmer | Wärmer |
| `sheet_climate_cooler` | Cooler | Kühler |
| `sheet_climate_mode` | Mode | Betrieb |
| `sheet_climate_mode_heat` | Heat | Heizen |
| `sheet_climate_mode_cool` | Cool | Kühlen |
| `sheet_climate_mode_auto` | Auto | Automatisch |
| `sheet_climate_mode_off` | Off | Aus |
| `sheet_climate_step_description` | %1$s, sets %2$s | %1$s, stellt %2$s ein |
| `sheet_error` | %1$s didn't respond. | %1$s reagiert nicht. |
| `sheet_camera_error` | The still did not load. | Das Standbild wurde nicht geladen. |
| `sheet_light_switch` | Light | Licht |
| `sheet_cover_open` | Open | Öffnen |
| `sheet_cover_stop` | Stop | Stopp |
| `sheet_cover_close` | Close | Schließen |
| `sheet_cover_position_description` | Position, %1$s open | Position, %1$s offen |
| `sheet_media_volume` | Volume | Lautstärke |
| `sheet_media_previous` | Previous | Zurück |
| `sheet_media_next` | Next | Weiter |
| `sheet_media_play` | Play | Abspielen |
| `sheet_media_pause` | Pause | Pausieren |
| `sheet_media_turn_off` | Turn off | Ausschalten |
| `sheet_last_changed` | Last changed %1$s | Zuletzt geändert %1$s |
| `sheet_state` | State | Zustand |
| `sheet_unavailable_body` | Home Assistant has no contact with this device right now. | Home Assistant hat gerade keinen Kontakt zu diesem Gerät. |
| `sheet_unavailable_advice_battery` | A new battery or a shorter radio path usually helps. | Meist hilft eine neue Batterie oder ein kürzerer Funkweg. |
| `sheet_unavailable_advice_power` | Check that it has power and is in range. | Prüf, ob es Strom hat und in Reichweite ist. |
| `sheet_confirm_unlock` | Unlock %1$s? | %1$s aufschließen? |
| `sheet_confirm_lock` | Lock %1$s? | %1$s abschließen? |
| `sheet_confirm_open` | Open %1$s? | %1$s öffnen? |
| `sheet_confirm_close` | Close %1$s? | %1$s schließen? |
| `sheet_unlock` | Unlock | Aufschließen |
| `sheet_lock` | Lock | Abschließen |
| `sheet_open` | Open | Öffnen |
| `sheet_close` | Close | Schließen |
| `sheet_brightness_description` | Brightness, %1$s | Helligkeit, %1$s |
| `sheet_volume_description` | Volume, %1$s | Lautstärke, %1$s |
| `sheet_code_placeholder` | Code | Code |
| `sheet_included_lights` | Lights | Lampen |

## edit
| Key | English | German |
|---|---|---|
| `edit_home_heading` | Edit Home | Zuhause bearbeiten |
| `edit_done` | Done | Fertig |
| `edit_add_card` | Add card | Kachel hinzufügen |
| `edit_backdrop` | Backdrop | Hintergrund |
| `edit_reset` | Reset | Zurücksetzen |
| `edit_reset_room` | Reset room | Raum zurücksetzen |
| `edit_new_group` | New group | Neue Gruppe |
| `edit_new_room` | New room | Neuer Raum |
| `edit_new_room_from_more` | Found in More | In „Weitere“ gefunden |
| `edit_new_room_from_more_choice` | %1$s · %2$d | %1$s · %2$d |
| `edit_open_room` | Open room | Raum öffnen |
| `edit_settings` | Settings | Einstellungen |
| `edit_name` | Name | Name |
| `edit_automatic_value` | Automatic: %1$s | Automatisch: %1$s |
| `edit_icon` | Icon | Symbol |
| `edit_image` | Image | Bild |
| `edit_image_none` | none | keins |
| `edit_image_album_art` | album art | Albumcover |
| `edit_image_camera_still` | camera still | Standbild |
| `edit_choose_image` | Choose image | Bild wählen |
| `edit_automatic` | Automatic | Automatisch |
| `edit_size` | Size | Größe |
| `edit_size_small` | Small | Klein |
| `edit_size_wide` | Wide | Breit |
| `edit_size_large` | Large | Groß |
| `edit_pin` | Pin to favourites | An Favoriten anheften |
| `edit_pin_body` | Stays on Home ahead of the others | Bleibt auf Zuhause vor den anderen |
| `edit_room` | Room | Raum |
| `edit_hide` | Hide | Ausblenden |
| `edit_hide_from_favourites` | Hide from favourites | Aus Favoriten ausblenden |
| `edit_show` | Show | Einblenden |
| `edit_reset_card` | Reset card | Kachel zurücksetzen |
| `edit_hide_room` | Hide room | Raum ausblenden |
| `edit_show_room` | Show room | Raum einblenden |
| `edit_weather` | Weather | Wetter |
| `edit_hide_weather` | Hide weather | Wetter ausblenden |
| `edit_show_weather` | Show weather | Wetter einblenden |
| `edit_backdrop_and_accent` | Backdrop and accent | Hintergrund und Akzentfarbe |
| `edit_home` | Home | Zuhause |
| `edit_from_home_assistant` | From Home Assistant | Aus Home Assistant |
| `edit_your_image` | Your image | Dein Bild |
| `edit_accent` | Accent colour | Akzentfarbe |
| `edit_accent_body` | Marks what is on and the main button. | Zeigt, was an ist, und den wichtigsten Knopf. |
| `edit_accent_lamp` | Lamp | Lampe |
| `edit_accent_moss` | Moss | Moos |
| `edit_accent_lagoon` | Lagoon | Lagune |
| `edit_accent_delft` | Delft | Delft |
| `edit_accent_heather` | Heather | Heide |
| `edit_accent_graphite` | Graphite | Graphit |
| `edit_reset_heading` | Reset to automatic | Auf automatisch zurücksetzen |
| `edit_reset_sub` | Home Assistant stays as it is | Home Assistant bleibt, wie es ist |
| `edit_reset_everything` | Everything | Alles |
| `edit_reset_button` | Reset | Zurücksetzen |
| `edit_reset_note` | Undo brings it back. | Mit Rückgängig holst du es zurück. |
| `edit_reset_summary` | %1$s: %2$s | %1$s: %2$s |
| `edit_reset_count_changes` (plurals) | 1 change \| %d changes | 1 Änderung \| %d Änderungen |
| `edit_reset_count_rooms` (plurals) | 1 room \| %d rooms | 1 Raum \| %d Räumen |
| `edit_reset_everything_summary` | %1$s in Home and %2$s | %1$s in Zuhause und %2$s |
| `edit_reset_everything_summary_home` | %1$s in Home | %1$s in Zuhause |
| `edit_reset_everything_summary_rooms` | %1$s in %2$s | %1$s in %2$s |
| `edit_no_changes` | No changes | Keine Änderungen |
| `edit_change_order` | order | Reihenfolge |
| `edit_change_sizes` | sizes | Größen |
| `edit_change_names` | names | Namen |
| `edit_change_icons` | icons | Symbole |
| `edit_change_images` | images | Bilder |
| `edit_change_hidden` | hidden cards | ausgeblendete Kacheln |
| `edit_change_favourites` | favourites | Favoriten |
| `edit_change_groups` | groups | Gruppen |
| `edit_change_rooms` | rooms | Räume |
| `edit_change_backdrop` | backdrop | Hintergrund |
| `edit_change_accent` | accent colour | Akzentfarbe |
| `edit_undo` | Undo | Rückgängig |
| `edit_undo_reset` | %1$s reset | %1$s zurückgesetzt |
| `edit_undo_reset_everything` | Everything reset | Alles zurückgesetzt |
| `edit_undo_hidden` | %1$s hidden | %1$s ausgeblendet |
| `edit_undo_shown` | %1$s shown | %1$s eingeblendet |
| `edit_undo_added` | %1$s added | %1$s hinzugefügt |
| `edit_undo_created` | %1$s created | %1$s erstellt |
| `edit_undo_moved` | %1$s moved to %2$s | %1$s nach %2$s verschoben |
| `edit_name_placeholder` | Name | Name |
| `edit_create` | Create | Erstellen |
| `edit_room_exists` | There is already a room with this name. | Es gibt schon einen Raum mit diesem Namen. |
| `edit_add_card_to` | To %1$s | Für %1$s |
| `edit_add_card_to_favourites` | To favourites | Für die Favoriten |
| `edit_add_card_search` | Search | Suchen |
| `edit_add_card_count` (plurals) | 1 control \| %d controls | 1 Eintrag \| %d Einträge |
| `edit_add_card_count_of` (plurals, by the total) | %1$d of %2$d control \| %1$d of %2$d controls | %1$d von %2$d Eintrag \| %1$d von %2$d Einträgen |
| `edit_add_card_auxiliary` | Not shown automatically | Nicht automatisch angezeigt |
| `edit_add` | Add | Hinzufügen |
| `edit_added` | Added | Hinzugefügt |
| `edit_add_card_no_match` | Nothing matches “%1$s” | Nichts passt zu „%1$s“ |
| `edit_add_card_no_match_body` | Search by name or room. | Such nach Name oder Raum. |
| `edit_crop_heading` | Choose the part to show | Ausschnitt wählen |
| `edit_crop_use` | Use image | Bild verwenden |
| `edit_type_light` | Light | Lampe |
| `edit_type_switch` | Switch | Schalter |
| `edit_type_climate` | Thermostat | Thermostat |
| `edit_type_cover` | Blind | Rollo |
| `edit_type_media` | Media | Medien |
| `edit_type_scene` | Scene | Szene |
| `edit_type_sensor` | Sensor | Sensor |
| `edit_type_detector` | Detector | Melder |
| `edit_type_lock` | Lock | Schloss |
| `edit_type_camera` | Camera | Kamera |
| `edit_type_generic` | Device | Gerät |

TalkBack in edit mode:

| Key | English | German |
|---|---|---|
| `edit_card_description` | %1$s, %2$s | %1$s, %2$s |
| `edit_hidden_description` | hidden | ausgeblendet |
| `edit_group_description` | %1$s, group | %1$s, Gruppe |
| `edit_change_action` | Change | Ändern |
| `edit_enter_action` | Edit | Bearbeiten |
| `edit_move_earlier_action` | Move earlier | Nach vorn |
| `edit_move_later_action` | Move later | Nach hinten |
| `edit_move_up_action` | Move up | Nach oben |
| `edit_move_down_action` | Move down | Nach unten |
| `edit_rename_action` | Rename | Umbenennen |
| `edit_unpin_action` | Unpin | Lösen |

Spoken icon names (`edit_icon_<name>`, used in "Automatic: …" and by TalkBack in the icon choice):

| Key | English | German |
|---|---|---|
| `edit_icon_light_ceiling` | ceiling light | Deckenlampe |
| `edit_icon_light_floor` | floor lamp | Stehlampe |
| `edit_icon_light_desk` | desk lamp | Schreibtischlampe |
| `edit_icon_light_table` | table lamp | Tischlampe |
| `edit_icon_light_wall` | wall light | Wandlampe |
| `edit_icon_light_bulb` | bulb | Glühbirne |
| `edit_icon_light_strip` | light strip | Lichtleiste |
| `edit_icon_outlet` | outlet | Steckdose |
| `edit_icon_switch` | switch | Schalter |
| `edit_icon_heating` | heating | Heizung |
| `edit_icon_thermostat` | thermostat | Thermostat |
| `edit_icon_cooling` | cooling | Kühlung |
| `edit_icon_fan` | fan | Ventilator |
| `edit_icon_blind` | blind | Rollo |
| `edit_icon_curtain` | curtain | Vorhang |
| `edit_icon_garage` | garage | Garage |
| `edit_icon_gate` | gate | Tor |
| `edit_icon_speaker` | speaker | Lautsprecher |
| `edit_icon_tv` | TV | Fernseher |
| `edit_icon_receiver` | receiver | Receiver |
| `edit_icon_scene` | scene | Szene |
| `edit_icon_scene_movie` | film | Film |
| `edit_icon_scene_night` | night | Nacht |
| `edit_icon_scene_morning` | morning | Morgen |
| `edit_icon_scene_evening` | evening | Abend |
| `edit_icon_scene_dinner` | dinner | Essen |
| `edit_icon_scene_relax` | relax | Entspannen |
| `edit_icon_scene_reading` | reading | Lesen |
| `edit_icon_scene_music` | music | Musik |
| `edit_icon_scene_off` | all off | Alles aus |
| `edit_icon_scene_leave` | leaving | Weggehen |
| `edit_icon_scene_arrive` | coming home | Heimkommen |
| `edit_icon_scene_bath` | bath | Bad |
| `edit_icon_scene_coffee` | coffee | Kaffee |
| `edit_icon_scene_sleep` | sleep | Schlafen |
| `edit_icon_humidity` | humidity | Luftfeuchte |
| `edit_icon_air` | air | Luft |
| `edit_icon_power` | power | Strom |
| `edit_icon_battery` | battery | Batterie |
| `edit_icon_illuminance` | daylight | Tageslicht |
| `edit_icon_sensor` | gauge | Messwert |
| `edit_icon_door` | door | Tür |
| `edit_icon_window` | window | Fenster |
| `edit_icon_motion` | motion | Bewegung |
| `edit_icon_leak` | water | Wassermelder |
| `edit_icon_smoke` | smoke | Rauchmelder |
| `edit_icon_detector` | detector | Melder |
| `edit_icon_lock` | lock | Schloss |
| `edit_icon_camera` | camera | Kamera |
| `edit_icon_generic` | device | Gerät |

## weather
| Key | English | German |
|---|---|---|
| `weather_unavailable` | Weather not available | Wetter nicht verfügbar |
| `weather_clear_night` | Clear | Klar |
| `weather_cloudy` | Cloudy | Bewölkt |
| `weather_exceptional` | Severe weather | Unwetter |
| `weather_fog` | Fog | Nebel |
| `weather_hail` | Hail | Hagel |
| `weather_lightning` | Thunderstorm | Gewitter |
| `weather_lightning_rainy` | Thunderstorm and rain | Gewitter mit Regen |
| `weather_partly_cloudy` | Partly cloudy | Teils bewölkt |
| `weather_pouring` | Heavy rain | Starkregen |
| `weather_rainy` | Rain | Regen |
| `weather_snowy` | Snow | Schnee |
| `weather_snowy_rainy` | Sleet | Schneeregen |
| `weather_sunny` | Sunny | Sonnig |
| `weather_windy` | Windy | Windig |
| `weather_windy_variant` | Windy and cloudy | Windig und bewölkt |
| `weather_description` | Weather, %1$s, %2$s | Wetter, %1$s, %2$s |
| `weather_day_description` | %1$s, %2$s to %3$s | %1$s, %2$s bis %3$s |

## connection
| Key | English | German |
|---|---|---|
| `connection_notice_starting` | Home Assistant is starting | Home Assistant startet |
| `connection_notice_reconnecting` | Reconnecting to Home Assistant | Verbinde neu mit Home Assistant |
| `connection_notice_unreachable` | Home Assistant not reachable | Home Assistant nicht erreichbar |
| `connection_notice_offline` | No network | Kein Netz |
| `connection_notice_home_only` | Home Assistant is reachable at home only | Home Assistant ist nur zu Hause erreichbar |
| `connection_notice_as_of` | as of %1$s | Stand %1$s |
| `connection_connected` | Connected | Verbunden |
| `connection_starting` | Starting | Startet |
| `connection_reconnecting` | Reconnecting | Verbindet neu |
| `connection_unreachable` | Not reachable | Nicht erreichbar |
| `connection_offline` | No network | Kein Netz |

## settings
| Key | English | German |
|---|---|---|
| `settings_heading` | Settings | Einstellungen |
| `settings_home_assistant` | Home Assistant | Home Assistant |
| `settings_home` | Home | Zuhause |
| `settings_address` | Address | Adresse |
| `settings_address_internal` | %1$s · at home | %1$s · zu Hause |
| `settings_address_external` | %1$s · away | %1$s · unterwegs |
| `settings_connection` | Connection | Verbindung |
| `settings_cleartext` | Unencrypted. Allowed on your home network only. | Unverschlüsselt. Nur in deinem Heimnetz erlaubt. |
| `settings_update` | Update | Update |
| `settings_version` | Version | Version |
| `settings_sign_out` | Sign out | Abmelden |
| `settings_sign_out_heading` | Sign out of %1$s? | Von %1$s abmelden? |
| `settings_sign_out_body` | The app forgets this home and its access. Home Assistant stays as it is. | Die App vergisst dieses Zuhause und den Zugang. Home Assistant bleibt, wie es ist. |

## update
Slots and English drafts from `decisions/update-mechanism.md` S7 and S8; the German is this pass's. `%1$s` is the version name; in `update_action_now_closes` and `update_status_ready_allow` the app's name is passed as an argument from `app_name`, never written into the string.

| Key | English | German |
|---|---|---|
| `update_notice` | Update %1$s is ready | Update %1$s ist bereit |
| `update_notice_description` | Update %1$s is ready. Opens Settings. | Update %1$s ist bereit. Öffnet die Einstellungen. |
| `update_status_up_to_date` | Up to date | Aktuell |
| `update_status_available` | %1$s is available · %2$s | %1$s ist verfügbar · %2$s |
| `update_action_download` | Download | Laden |
| `update_status_downloading` | Downloading %1$s | %1$s wird geladen |
| `update_progress` | %1$s of %2$s | %1$s von %2$s |
| `update_status_ready_on_leave` | %1$s installs when you leave the app | %1$s wird installiert, sobald du die App verlässt |
| `update_action_now` | Update now | Jetzt aktualisieren |
| `update_action_now_closes` | %1$s closes to install it | %1$s schließt sich dafür |
| `update_status_ready_allow` | %1$s is ready. %2$s needs your permission to install updates | %1$s ist bereit. %2$s braucht deine Erlaubnis, um Updates zu installieren |
| `update_action_allow` | Allow | Erlauben |
| `update_status_ready` | %1$s is ready | %1$s ist bereit |
| `update_action_install` | Install | Installieren |
| `update_status_installed` | Updated to %1$s | Aktualisiert auf %1$s |
| `update_error_unreachable` | Could not check for updates | Suche nach Updates nicht möglich |
| `update_error_damaged` | The download was damaged and was removed | Der Download war beschädigt und wurde gelöscht |
| `update_error_foreign` | This update is not from the usual source and was not installed | Dieses Update kommt nicht aus der gewohnten Quelle und wurde nicht installiert |
| `update_error_install_failed` | The update could not be installed | Das Update ließ sich nicht installieren |
| `update_error_blocked` | Android blocked this update | Android hat dieses Update blockiert |

Pass 1's keys `update_ready`, `update_install`, `update_ready_description`, `update_up_to_date`, `update_check_now`, `update_checking`, `update_download_and_install`, `update_verifying`, `update_not_finished`, `update_allow_installs`, `update_open_android_settings`, `update_failed_network`, `update_failed_checksum` and `update_check_failed` are withdrawn with the update row on Home and "Check now".

## Units spoken by TalkBack
Units that TalkBack reads poorly get a spoken form. Keys are `card_unit_<unit>_description` with the unit spelled in ASCII letters (round 0):

| Unit | Key | English | German |
|---|---|---|---|
| ppm | `card_unit_ppm_description` | parts per million | Teile pro Million |
| kWh | `card_unit_kwh_description` | kilowatt hours | Kilowattstunden |
| W | `card_unit_w_description` | watts | Watt |
| lx | `card_unit_lx_description` | lux | Lux |
| µg/m³ | `card_unit_ugm3_description` | micrograms per cubic metre | Mikrogramm pro Kubikmeter |
| hPa | `card_unit_hpa_description` | hectopascals | Hektopascal |

Other units are passed as sent.
