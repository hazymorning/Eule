package io.github.hazymorning.zuhause.haclient

/**
 * What a robot vacuum is doing, its activity as Home Assistant reports it: cleaning, in its dock, standing off its
 * dock with nothing to do, paused in the middle of a run, on its way back to the dock, or stuck and needing help.
 */
public enum class VacuumPhase { Cleaning, Docked, Idle, Paused, Returning, Error }
