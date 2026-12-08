package io.github.hazymorning.zuhause.feature.now

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class TopicsTest {
    @Test
    fun `before the user chooses, every topic shows but weak batteries`() {
        assertEquals(NowTopic.entries.toSet() - NowTopic.Batteries, shownTopics(NowChoices()))
    }

    @Test
    fun `the user turns each topic on or off for themselves`() {
        val choices =
            NowChoices()
                .with(NowTopic.Weather, isOn = false)
                .with(NowTopic.Batteries, isOn = true)
                .with(NowTopic.Updates, isOn = false)
                .with(NowTopic.Updates, isOn = true)
        assertEquals(
            setOf(NowTopic.Alarms, NowTopic.Openings, NowTopic.Updates, NowTopic.System, NowTopic.Batteries),
            shownTopics(choices),
        )
    }

    @Test
    fun `a user's choices are kept by topic and read back as they were`() {
        val choices = NowChoices().with(NowTopic.Updates, isOn = false).with(NowTopic.Batteries, isOn = true)
        val json = choices.toJson().toString()
        assertEquals("""{"updates":false,"batteries":true}""", json)
        assertEquals(choices, NowChoices.of(Json.parseToJsonElement(json)))
    }

    @Test
    fun `a choice this version cannot read counts as none, and the others still do`() {
        val kept = """{"updates":false,"weather":true,"alarms":"off","pets":false}"""
        val readable = NowChoices().with(NowTopic.Updates, isOn = false).with(NowTopic.Weather, isOn = true)
        assertEquals(readable, NowChoices.of(Json.parseToJsonElement(kept)))
        assertEquals(NowChoices(), NowChoices.of(Json.parseToJsonElement("[1]")))
        assertEquals(NowChoices(), NowChoices.of(null))
    }
}
