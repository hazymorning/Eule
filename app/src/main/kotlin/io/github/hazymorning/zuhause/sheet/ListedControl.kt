package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * One control as a sheet lists it: a sensor or detector of the card's device, or a light a group includes. [name] is
 * the one it has there: a sensor's without its device's in front, which the sheet's head says, a light's whole.
 */
data class ListedControl(val id: ControlId, val name: String, val control: Control, val state: ControlState)
