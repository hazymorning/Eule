package io.github.hazymorning.zuhause.layout

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OutdoorsTest {
    private val classes =
        listOf(
            RoomWord(classId = "living", name = "Wohnzimmer", words = listOf("Wohnzimmer"), stems = emptyList()),
            RoomWord(
                classId = "garden",
                name = "Garten",
                words = listOf("Garten", "garden"),
                stems = listOf("Garten"),
                isOutdoors = true,
            ),
        )

    @Test
    fun `a room named for a class that lies outdoors is outdoors, by its word or its stem`() {
        assertTrue(classes.isOutdoors(listOf("Garden")))
        assertTrue(classes.isOutdoors(listOf("Gartenhaus")))
    }

    @Test
    fun `a room of any other class, or of none, is inside`() {
        assertFalse(classes.isOutdoors(listOf("Wohnzimmer")))
        assertFalse(classes.isOutdoors(listOf("Werkstatt")))
        assertFalse(classes.isOutdoors(emptyList()))
    }

    @Test
    fun `the first name that matches a class tells, as the server's name goes before the user's own`() {
        assertTrue(classes.isOutdoors(listOf("Garten", "Wohnzimmer")))
        assertFalse(classes.isOutdoors(listOf("Wohnzimmer", "Garten")))
    }
}
