package com.example.data

import com.example.model.ReviewDeckItem

object MockReview {
    const val BASE_READY_COUNT = 16
    const val BASE_READY_WORDS = 12
    const val BASE_READY_PHRASES = 4
    const val INITIAL_REVIEWED_TODAY = 8
    const val DAILY_GOAL = 15

    val sampleDeck: List<ReviewDeckItem> = listOf(
        ReviewDeckItem(
            id = "rev_1",
            term = "Overwhelmed",
            partOfSpeech = "adjective",
            ipa = "/ˌoʊvərˈwelmd/",
            persianMeaning = "مستأصل، تحت فشار شدید",
            exampleEn = "\"I felt overwhelmed by all the work.\"",
            quizOptions = listOf(
                "مستأصل، تحت فشار شدید",
                "در نهایت، سرانجام",
                "کنجکاو",
                "عجله نکن",
            ),
        ),
        ReviewDeckItem(
            id = "rev_2",
            term = "Eventually",
            partOfSpeech = "adverb",
            ipa = "/ɪˈventʃuəli/",
            persianMeaning = "در نهایت، سرانجام",
            exampleEn = "\"Eventually, everything worked out.\"",
            quizOptions = listOf(
                "قدردانی کردن",
                "در نهایت، سرانجام",
                "مشتاق چیزی بودن",
                "کنجکاو",
            ),
        ),
        ReviewDeckItem(
            id = "rev_3",
            term = "Take your time",
            partOfSpeech = "phrase",
            ipa = "",
            persianMeaning = "عجله نکن، با آرامش انجام بده",
            exampleEn = "\"Take your time. We don't need to hurry.\"",
            quizOptions = listOf(
                "منطقیه، متوجه شدم",
                "عجله نکن، با آرامش انجام بده",
                "در نهایت، سرانجام",
                "تحت فشار",
            ),
        ),
    )
}
