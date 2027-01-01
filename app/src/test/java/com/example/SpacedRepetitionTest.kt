package com.example

import com.example.domain.usecase.ReviewOutcome
import com.example.domain.usecase.SpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {

    private val now = 1_700_000_000_000L

    @Test
    fun correctOutcomeAdvancesFromLearningToLearnedAndGrowsInterval() {
        val first = SpacedRepetition.calculateNext(outcome = ReviewOutcome.CORRECT, nowMillis = now)
        assertEquals("LEARNING", first.status)
        assertEquals(1, first.intervalDays)
        assertEquals(1, first.repetitionCount)

        val second = SpacedRepetition.calculateNext(
            currentEase = first.easeFactor,
            currentIntervalDays = first.intervalDays,
            currentReps = first.repetitionCount,
            outcome = ReviewOutcome.CORRECT,
            nowMillis = now,
        )
        assertEquals("LEARNED", second.status)
        assertEquals(3, second.intervalDays)
        assertEquals(2, second.repetitionCount)
        assertTrue(second.easeFactor > first.easeFactor)
    }

    @Test
    fun wrongOutcomeResetsRepetitionsAndMarksNeedsPractice() {
        val reset = SpacedRepetition.calculateNext(
            currentEase = 2.5f,
            currentIntervalDays = 6,
            currentReps = 3,
            outcome = ReviewOutcome.WRONG,
            nowMillis = now,
        )
        assertEquals("NEEDS_PRACTICE", reset.status)
        assertEquals(0, reset.repetitionCount)
        assertEquals(0, reset.intervalDays)
        assertTrue(reset.easeFactor < 2.5f)
    }

    @Test
    fun hardOutcomeKeepsLearningAndReducesEaseFactor() {
        val hard = SpacedRepetition.calculateNext(
            currentEase = 2.5f,
            currentIntervalDays = 4,
            currentReps = 2,
            outcome = ReviewOutcome.HARD,
            nowMillis = now,
        )
        assertEquals("LEARNING", hard.status)
        assertTrue(hard.easeFactor < 2.5f)
        assertTrue(hard.intervalDays >= 4)
    }
}
