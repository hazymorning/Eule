package io.github.hazymorning.zuhause.haclient

/** What a robot vacuum can be asked to do, each by its own action of Home Assistant's vacuum domain. */
public enum class VacuumAction(internal val service: String) {
    /** Starts a run, or resumes a paused one. */
    Start("start"),

    /** Pauses a run where the robot is. */
    Pause("pause"),

    /** Ends a run where the robot is. */
    Stop("stop"),

    /** Sends the robot back to its dock. */
    ReturnHome("return_to_base"),

    /** Makes the robot known where it is, usually by a sound. */
    Locate("locate"),

    /** Cleans the spot the robot stands on. */
    CleanSpot("clean_spot"),
}
