package io.github.hazymorning.zuhause.design.component

/**
 * What a climate control is doing, as its card shows it (components 3.7): heating, cooling, drying
 * or running its fan (the card is lit), idle in a mode, or off.
 */
public enum class ClimateActivity {
    Heating,
    Cooling,
    Drying,
    Fan,
    Idle,
    Off,
}
