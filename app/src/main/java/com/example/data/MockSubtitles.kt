package com.example.data

import com.example.model.SubtitleCue
import com.example.model.WordDictionaryEntry

object MockSubtitles {
    val cues: List<SubtitleCue> = listOf(
        SubtitleCue(
            id = "cue_0",
            index = 0,
            timestamp = "12:20",
            englishText = "Do you ever feel like everything is moving too fast?",
            persianText = "آیا تا به حال احساس کرده‌ای که همه‌چیز خیلی سریع پیش می‌رود؟",
            explanationEn = "This question asks if someone ever feels overwhelmed by the pace of daily life.",
            explanationFa = "ساختار \"Do you ever feel like...\" برای پرسیدن درباره تجربه‌ها یا احساسات گاه‌به‌گاه به کار می‌رود.",
        ),
        SubtitleCue(
            id = "cue_1",
            index = 1,
            timestamp = "12:35",
            englishText = "I felt completely overwhelmed by everything happening around me.",
            persianText = "از تمام اتفاقاتی که اطرافم رخ می‌داد کاملاً احساس درماندگی می‌کردم.",
            explanationEn = "This sentence describes feeling mentally or emotionally overloaded by everything going on around you.",
            explanationFa = "عبارت \"felt overwhelmed by ...\" برای بیان احساس فشار یا درماندگی در برابر اتفاقات و مسئولیت‌ها به کار می‌رود.",
        ),
        SubtitleCue(
            id = "cue_2",
            index = 2,
            timestamp = "12:48",
            englishText = "Sometimes, you just need to slow down.",
            persianText = "گاهی اوقات فقط لازم است کمی سرعتت را کم کنی و آرام بگیری.",
            explanationEn = "\"Slow down\" means to take a break, reduce stress, and stop rushing.",
            explanationFa = "فعل عبارتی \"slow down\" به معنای آهسته‌تر کردن روند کار یا استراحت کردن برای کاهش فشار است.",
        ),
    )

    val wordDictionary: Map<String, WordDictionaryEntry> = mapOf(
        "i" to WordDictionaryEntry(
            key = "i",
            word = "I",
            partOfSpeech = "Pronoun",
            ipa = "/aɪ/",
            persianMeaning = "من",
            exampleEn = "\"I need a quiet moment to think.\"",
            exampleFa = "برای فکر کردن به یک لحظه آرامش نیاز دارم.",
        ),
        "felt" to WordDictionaryEntry(
            key = "felt",
            word = "felt",
            partOfSpeech = "Verb (Past)",
            ipa = "/felt/",
            persianMeaning = "احساس کردم، حس کردم",
            exampleEn = "\"She felt much calmer after talking.\"",
            exampleFa = "بعد از صحبت کردن احساس آرامش بیشتری کرد.",
        ),
        "completely" to WordDictionaryEntry(
            key = "completely",
            word = "completely",
            partOfSpeech = "Adverb",
            ipa = "/kəmˈpliːtli/",
            persianMeaning = "کاملاً، به‌طور کامل",
            exampleEn = "\"I completely agree with your point.\"",
            exampleFa = "کاملاً با نظر شما موافق هستم.",
        ),
        "overwhelmed" to WordDictionaryEntry(
            key = "overwhelmed",
            word = "overwhelmed",
            partOfSpeech = "Adjective",
            ipa = "/ˌoʊvərˈwelmd/",
            persianMeaning = "درمانده، مستأصل، تحت فشار",
            exampleEn = "\"I felt completely overwhelmed by everything happening around me.\"",
            exampleFa = "به خاطر حجم زیاد کارها احساس می‌کردم تحت فشار هستم.",
        ),
        "by" to WordDictionaryEntry(
            key = "by",
            word = "by",
            partOfSpeech = "Preposition",
            ipa = "/baɪ/",
            persianMeaning = "توسط، به وسیله، از",
            exampleEn = "\"He was surprised by the news.\"",
            exampleFa = "از شنیدن آن خبر غافلگیر شد.",
        ),
        "everything" to WordDictionaryEntry(
            key = "everything",
            word = "everything",
            partOfSpeech = "Pronoun",
            ipa = "/ˈevriθɪŋ/",
            persianMeaning = "همه‌چیز",
            exampleEn = "\"Everything will work out in the end.\"",
            exampleFa = "در نهایت همه‌چیز درست خواهد شد.",
        ),
        "happening" to WordDictionaryEntry(
            key = "happening",
            word = "happening",
            partOfSpeech = "Verb / Participle",
            ipa = "/ˈhæpənɪŋ/",
            persianMeaning = "در حال رخ دادن، اتفاق افتادن",
            exampleEn = "\"What is happening outside right now?\"",
            exampleFa = "الان بیرون چه اتفاقی در حال افتادن است؟",
        ),
        "around" to WordDictionaryEntry(
            key = "around",
            word = "around",
            partOfSpeech = "Preposition",
            ipa = "/əˈraʊnd/",
            persianMeaning = "اطراف، دور و بر",
            exampleEn = "\"Look around and take a deep breath.\"",
            exampleFa = "اطرافت را نگاه کن و یک نفس عمیق بکش.",
        ),
        "me" to WordDictionaryEntry(
            key = "me",
            word = "me",
            partOfSpeech = "Pronoun",
            ipa = "/miː/",
            persianMeaning = "من، مرا، به من",
            exampleEn = "\"Can you explain that part to me?\"",
            exampleFa = "می‌توانی آن بخش را برای من توضیح بدهی؟",
        ),
        "sometimes" to WordDictionaryEntry(
            key = "sometimes",
            word = "sometimes",
            partOfSpeech = "Adverb",
            ipa = "/ˈsʌmtaɪmz/",
            persianMeaning = "گاهی اوقات",
            exampleEn = "\"Sometimes I watch English movies without pausing.\"",
            exampleFa = "گاهی اوقات فیلم‌های انگلیسی را بدون توقف تماشا می‌کنم.",
        ),
        "slow" to WordDictionaryEntry(
            key = "slow",
            word = "slow",
            partOfSpeech = "Verb / Adjective",
            ipa = "/sloʊ/",
            persianMeaning = "آهسته کردن، کند",
            exampleEn = "\"Try to slow down when speaking.\"",
            exampleFa = "سعی کن هنگام صحبت کردن آرام‌تر حرف بزنی.",
        ),
        "down" to WordDictionaryEntry(
            key = "down",
            word = "down",
            partOfSpeech = "Adverb",
            ipa = "/daʊn/",
            persianMeaning = "پایین، آرام‌تر",
            exampleEn = "\"Please sit down and relax.\"",
            exampleFa = "لطفاً بنشین و استراحت کن.",
        ),
        "moving" to WordDictionaryEntry(
            key = "moving",
            word = "moving",
            partOfSpeech = "Verb / Participle",
            ipa = "/ˈmuːvɪŋ/",
            persianMeaning = "در حال حرکت، پیش رفتن",
            exampleEn = "\"The conversation was moving quickly.\"",
            exampleFa = "گفت‌وگو خیلی سریع پیش می‌رفت.",
        ),
        "fast" to WordDictionaryEntry(
            key = "fast",
            word = "fast",
            partOfSpeech = "Adverb / Adjective",
            ipa = "/fæst/",
            persianMeaning = "سریع، تند",
            exampleEn = "\"He speaks very fast when excited.\"",
            exampleFa = "وقتی هیجان‌زده می‌شود خیلی سریع صحبت می‌کند.",
        ),
    )

    fun lookupWord(rawToken: String): WordDictionaryEntry {
        val clean = rawToken.trim().trim { it in ".,!?;:\"'()" }
        val key = clean.lowercase()
        return wordDictionary[key] ?: WordDictionaryEntry(
            key = key,
            word = clean.ifEmpty { "overwhelmed" },
            partOfSpeech = "Word",
            ipa = "/$key/",
            persianMeaning = "معنی نمونه در حالت نمایشی",
            exampleEn = "\"$clean\" appears in this subtitle line.",
            exampleFa = "ترجمه و مثال کامل پس از اتصال به سرویس لغت نمایش داده می‌شود.",
        )
    }
}
