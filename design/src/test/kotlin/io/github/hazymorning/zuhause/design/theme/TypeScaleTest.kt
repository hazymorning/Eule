package io.github.hazymorning.zuhause.design.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The type scale keeps to five sizes for what is read, and the badge's figures, in two weights and nothing else, so
 * that a screen reads as one: each text takes the style of its role ([TextStyles]) and none sets its own.
 */
class TypeScaleTest {
    private val styles = with(TextStyles) { listOf(display, title, cardTitle, heading, body, label, small) }

    @Test
    fun `two weights, no more`() {
        assertEquals(2, styles.map { it.fontWeight }.distinct().size)
    }

    @Test
    fun `five sizes to read, and the badge's figures under them`() {
        val read = styles - TextStyles.small
        assertEquals(listOf(30f, 20f, 18f, 15f, 13f), read.map { it.fontSize.value }.distinct())
        assertEquals(11f, TextStyles.small.fontSize.value)
    }

    @Test
    fun `a name is as large as the text around it, its weight sets it apart`() {
        assertEquals(TextStyles.body.fontSize, TextStyles.heading.fontSize)
        assertNotEquals(TextStyles.body.fontWeight, TextStyles.heading.fontWeight)
    }
}
