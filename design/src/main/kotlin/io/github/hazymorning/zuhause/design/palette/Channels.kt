package io.github.hazymorning.zuhause.design.palette

// Colours are 8-bit sRGB ARGB ints.

/** Channel 0 (red), 1 (green) or 2 (blue) of an ARGB colour. */
internal fun channelOf(argb: Int, channel: Int): Int = argb shr (2 - channel) * BITS and CHANNEL

internal fun red(argb: Int): Int = channelOf(argb = argb, channel = 0)

internal fun green(argb: Int): Int = channelOf(argb = argb, channel = 1)

internal fun blue(argb: Int): Int = channelOf(argb = argb, channel = 2)

internal fun argb(red: Int, green: Int, blue: Int): Int = OPAQUE or (red shl 2 * BITS) or (green shl BITS) or blue

internal const val BITS = 8
internal const val CHANNEL = 0xFF

/** Values per pixel in a buffer of channels: red, green and blue. */
internal const val CHANNELS = 3

private const val OPAQUE = 0xFF shl CHANNELS * BITS
