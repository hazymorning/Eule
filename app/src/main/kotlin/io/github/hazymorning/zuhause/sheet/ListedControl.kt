package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * One control as a sheet lists it: a sensor or detector of the card's device, or a light a group includes. [name] is
 * the control's, or its device's when the control has none of its own.
 */
data class ListedControl(val id: ControlId, val name: String, val control: Control, val state: ControlState)
