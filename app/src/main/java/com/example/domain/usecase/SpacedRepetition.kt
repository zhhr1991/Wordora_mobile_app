package com.example.domain.usecase

import kotlin.math.roundToInt

enum class ReviewOutcome {
    CORRECT,
    HARD,
    WRONG,
    SKIPPED,
}

data class SrsState(
    val status: String, // NEW, LEARNING, LEARNED, NEEDS_PRACTICE
    val easeFactor: Float,
    val intervalDays: Int,
    val repetitionCount: Int,
    val nextReviewAt: Long,
    val lastReviewedAt: Long,
)

/**
 * Transparent SM-2-inspired spaced repetition scheduler operating purely offline.
 */
object SpacedRepetition {
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private const val MILLIS_PER_HOUR = 60L * 60L * 1000L
    private const val MIN_EASE_FACTOR = 1.3f

    fun calculateNext(
        currentEase: Float = 2.5f,
        currentIntervalDays: Int = 0,
        currentReps: Int = 0,
        outcome: ReviewOutcome,
        nowMillis: Long,
    ): SrsState {
        return when (outcome) {
            ReviewOutcome.WRONG -> {
                SrsState(
                    status = "NEEDS_PRACTICE",
                    easeFactor = (currentEase - 0.2f).coerceAtLeast(MIN_EASE_FACTOR),
                    intervalDays = 0,
                    repetitionCount = 0,
                    nextReviewAt = nowMillis + 10L * 60L * 1000L, // retry in 10 minutes
                    lastReviewedAt = nowMillis,
                )
            }

            ReviewOutcome.HARD -> {
                val nextDays = if (currentIntervalDays <= 1) 1 else (currentIntervalDays * 1.2f).roundToInt()
                SrsState(
                    status = "LEARNING",
                    easeFactor = (currentEase - 0.1f).coerceAtLeast(MIN_EASE_FACTOR),
                    intervalDays = nextDays,
                    repetitionCount = currentReps + 1,
                    nextReviewAt = nowMillis + if (nextDays == 1) 12L * MILLIS_PER_HOUR else nextDays * MILLIS_PER_DAY,
                    lastReviewedAt = nowMillis,
                )
            }

            ReviewOutcome.CORRECT -> {
                val nextReps = currentReps + 1
                val nextDays = when (nextReps) {
                    1 -> 1
                    2 -> 3
                    else -> (currentIntervalDays.coerceAtLeast(2) * currentEase).roundToInt().coerceAtLeast(4)
                }
                SrsState(
                    status = if (nextReps >= 2) "LEARNED" else "LEARNING",
                    easeFactor = (currentEase + 0.1f).coerceAtMost(3.2f),
                    intervalDays = nextDays,
                    repetitionCount = nextReps,
                    nextReviewAt = nowMillis + nextDays * MILLIS_PER_DAY,
                    lastReviewedAt = nowMillis,
                )
            }

            ReviewOutcome.SKIPPED -> {
                SrsState(
                    status = if (currentReps == 0) "NEW" else "LEARNING",
                    easeFactor = currentEase.coerceAtLeast(MIN_EASE_FACTOR),
                    intervalDays = currentIntervalDays,
                    repetitionCount = currentReps,
                    nextReviewAt = nowMillis + 4L * MILLIS_PER_HOUR,
                    lastReviewedAt = nowMillis,
                )
            }
        }
    }
}
