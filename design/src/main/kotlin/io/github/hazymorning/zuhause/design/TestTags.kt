package io.github.hazymorning.zuhause.design

/**
 * Test tags of the controls the emulator scenarios drive, whatever their text, language or place, and of what a test
 * measures that TalkBack leaves out. The app's root exposes test tags as resource ids, so a scenario finds them with
 * `By.res`.
 */
public object TestTags {
    public const val CONNECT_ENTER_ADDRESS: String = "connect_enter_address"
    public const val CONNECT_ADDRESS: String = "connect_address"
    public const val CONNECT: String = "connect"
    public const val PROPOSAL_USE: String = "proposal_use"
    public const val HOME_NOW: String = "home_now"
    public const val SETTINGS_EDIT: String = "settings_edit"
    public const val HOME_ALL_FAVOURITES: String = "home_all_favourites"
    public const val SETTINGS: String = "settings"
    public const val SHEET: String = "sheet"
    public const val SHEET_CLOSE: String = "sheet_close"
    public const val EDIT_DONE: String = "edit_done"
    public const val EDIT_ADD: String = "edit_add"
    public const val BARS: String = "bars"
    public const val TAB_HOME: String = "tab_home"
    public const val TAB_MUSIC: String = "tab_music"
    public const val TAB_REMOTE: String = "tab_remote"
    public const val TAB_LIGHTS: String = "tab_lights"
    public const val TAB_FAVOURITES: String = "tab_favourites"
    public const val TAB_SEARCH: String = "tab_search"
    public const val TAB_ROOM: String = "tab_room"
    public const val TAB_SETTINGS: String = "tab_settings"

    /** The words at the start of a page's bar, which repeat its head once that has gone up under the bar. */
    public const val BAR_WORDS: String = "bar_words"

    /** A robot vacuum's suction choice in its sheet. */
    public const val SUCTION: String = "suction"

    /** Home's card of the room with the id [room]. */
    public fun room(room: String): String = "room_$room"

    /** The device card whose main control has the id [control]. */
    public fun card(control: String): String = "card_$control"
}
