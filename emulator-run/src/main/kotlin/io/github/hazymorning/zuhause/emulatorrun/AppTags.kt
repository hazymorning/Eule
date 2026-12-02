package io.github.hazymorning.zuhause.emulatorrun

/** The app's TestTags. This module runs against the minified release APK and cannot import them. */
internal object AppTags {
    const val ENTER_ADDRESS = "connect_enter_address"
    const val ADDRESS = "connect_address"
    const val CONNECT = "connect"
    const val PROPOSAL_USE = "proposal_use"
    const val HOME_SETTINGS = "home_settings"
    const val WEATHER = "home_weather"
    const val SETTINGS = "settings"
    const val SHEET = "sheet"
    const val SHEET_CLOSE = "sheet_close"
    const val EDIT_DONE = "edit_done"
    const val BARS = "bars"
    const val TAB_HOME = "tab_home"
    const val TAB_MUSIC = "tab_music"
    const val TAB_REMOTE = "tab_remote"
    const val TAB_LIGHTS = "tab_lights"
    const val TAB_FAVOURITES = "tab_favourites"

    /** Home's card of the living room, in the row of rooms that ends Home. */
    const val ROOM = "room_living_room"

    /** The living room's ceiling light: a favourite on Home and a card in its room. */
    const val CEILING = "card_light.living_room_ceiling"
}
