package io.github.hazymorning.malu.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageBudgetTest {
    @Test
    fun messagesAreReadUpToTheBudgetOfASecond() {
        val budget = MessageBudget(perSecond = 100, least = 1)
        assertTrue(budget.take(60, now = 5_000))
        assertTrue(budget.take(40, now = 5_500))
        assertFalse(budget.take(1, now = 5_999))
    }

    @Test
    fun thenNoneUntilTheNextSecond() {
        val budget = MessageBudget(perSecond = 100, least = 1)
        assertTrue(budget.take(90, now = 5_000))
        assertFalse(budget.take(20, now = 5_100))
        // Spent: a small message later in the same second is dropped as well.
        assertFalse(budget.take(5, now = 5_200))
        assertTrue(budget.take(100, now = 6_000))
    }

    @Test
    fun aFloodOfShortMessagesEndsSoonToo() {
        // Each message is read and acted on, which takes its time however short it is.
        val budget = MessageBudget(perSecond = 4 shl 20, least = 16 shl 10)
        repeat(256) { assertTrue(budget.take(10, now = 5_000L + it)) }
        assertFalse(budget.take(10, now = 5_900))
        assertTrue(budget.take(10, now = 6_000))
    }
}
