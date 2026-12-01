package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * One control as a sheet lists it: a sensor's reading, or a light a group includes. [name] is the control's, or its
 * device's when the control has none of its own.
 */
data class Reading(val id: ControlId, val name: String, val control: Control, val state: ControlState)
