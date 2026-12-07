package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Person
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopicsTest {
    @Test
    fun `a topic shows to everyone, to those named, to all but those named, or to nobody`() {
        val audiences =
            listOf(Audience.Everyone, Audience.Only(listOf(ANNA)), Audience.Except(listOf(ANNA)), Audience.Nobody)
        assertEquals(listOf(true, true, false, false), audiences.map { it.includes(ControlId(ANNA)) })
        assertEquals(listOf(true, false, true, false), audiences.map { it.includes(ControlId(BEN)) })
        // Someone signed in as no person of the home is never among those named.
        assertEquals(listOf(true, false, true, false), audiences.map { it.includes(null) })
    }

    @Test
    fun `the user is the person Home Assistant links them to`() {
        val people = listOf(person(ANNA, "anna-user"), person(BEN, userId = null))
        assertEquals(ControlId(ANNA), people.viewer("anna-user"))
        assertNull(people.viewer("guest-user"))
        assertNull(people.viewer(null))
    }

    @Test
    fun `before an administrator sets a rule, every topic shows to everyone but weak batteries`() {
        val rules = NowRules()
        val expected =
            NowTopic.entries.associateWith { if (it == NowTopic.Batteries) Audience.Nobody else Audience.Everyone }
        assertEquals(expected, NowTopic.entries.associateWith(rules::audienceOf))
    }

    @Test
    fun `the rules show each topic to its audience, and the user's own choices only take away`() {
        val rules =
            NowRules()
                .with(NowTopic.Updates, Audience.Only(listOf(ANNA)))
                .with(NowTopic.Openings, Audience.Except(listOf(BEN)))
                .with(NowTopic.Batteries, Audience.Everyone)
                .with(NowTopic.System, Audience.Nobody)
        val annaTurnedOff = NowChoices().with(NowTopic.Weather, isOn = false)
        assertEquals(
            setOf(NowTopic.Alarms, NowTopic.Openings, NowTopic.Updates, NowTopic.Batteries),
            shownTopics(rules, annaTurnedOff, ControlId(ANNA)),
        )
        assertEquals(
            setOf(NowTopic.Weather, NowTopic.Alarms, NowTopic.Batteries),
            shownTopics(rules, NowChoices(), ControlId(BEN)),
        )
        // Choices cannot add what the rules leave out.
        val all = NowChoices().with(NowTopic.System, isOn = true)
        assertEquals(
            setOf(NowTopic.Weather, NowTopic.Alarms, NowTopic.Openings, NowTopic.Batteries),
            shownTopics(rules, all, null),
        )
    }

    @Test
    fun `the rules are kept by topic and read back as they were`() {
        val rules =
            NowRules()
                .with(NowTopic.Updates, Audience.Only(listOf(ANNA, BEN)))
                .with(NowTopic.Batteries, Audience.Everyone)
                .with(NowTopic.Openings, Audience.Except(listOf(BEN)))
        val json = rules.toJson().toString()
        assertEquals(
            """{"updates":{"type":"only","people":["$ANNA","$BEN"]},"batteries":{"type":"everyone"},""" +
                """"openings":{"type":"except","people":["$BEN"]}}""",
            json,
        )
        assertEquals(rules, NowRules.of(Json.parseToJsonElement(json)))
    }

    @Test
    fun `a rule this version cannot read counts as none, and the others still do`() {
        val kept =
            """{"updates":{"type":"only","people":["$ANNA"]},"alarms":{"type":"family"},"weather":"x",""" +
                """"pets":{"type":"nobody"}}"""
        val readable = NowRules(mapOf(NowTopic.Updates to Audience.Only(listOf(ANNA))))
        assertEquals(readable, NowRules.of(Json.parseToJsonElement(kept)))
        assertEquals(NowRules(), NowRules.of(Json.parseToJsonElement("[1]")))
        assertEquals(NowRules(), NowRules.of(null))
    }

    @Test
    fun `a user's choices are kept as the topics they turned off`() {
        val choices =
            NowChoices()
                .with(NowTopic.Updates, isOn = false)
                .with(NowTopic.Weather, isOn = false)
                .with(NowTopic.Weather, isOn = true)
        assertEquals("""{"updates":false}""", choices.toJson().toString())
        assertEquals(NowTopic.entries.filter { it != NowTopic.Updates }, NowTopic.entries.filter(choices::isOn))
        val kept = """{"updates":false,"weather":true,"alarms":"off","pets":false}"""
        assertEquals(choices, NowChoices.of(Json.parseToJsonElement(kept)))
        assertEquals(NowChoices(), NowChoices.of(null))
    }

    private fun person(id: String, userId: String?) = Person(ControlId(id), name = id, userId = userId, picture = null)
}

private const val ANNA = "person.anna"
private const val BEN = "person.ben"
