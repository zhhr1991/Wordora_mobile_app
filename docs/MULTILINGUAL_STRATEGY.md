# LingoClip — Multilingual Architecture Strategy (Stage 1)

**Status:** Proposal for Review & Approval  
**Initial Release (v1.0):** App Language = `en` (English) • Learning Language = `en` (English) • Translation Language = `fa` (Persian)  
**Future Targets:** Arabic (`ar`), Spanish (`es`), French (`fr`), German (`de`), Turkish (`tr`), Japanese (`ja`), Korean (`ko`), Chinese (`zh`), and others.

---

## 1. Three Independent Language Axes

LingoClip **must never** conflate or hardcode these three concepts:

| Concept | Definition | Stored In | v1.0 Default | Example Future |
|---|---|---|---|---|
| **App Language** (`appLanguage`) | UI chrome: tabs, buttons, menus, empty states, dialogs, accessibility labels | DataStore + Android `LocaleManager` / `locales_config.xml` | `en` | `fa`, `ar`, `es`, `de`, `tr` |
| **Learning Language** (`learningLanguage`) | The language spoken in imported videos and original subtitles | Per-video record + user default in DataStore | `en` | `es`, `fr`, `de`, `ja`, `tr` |
| **Translation Language** (`translationLanguage`) | The language used for meanings, sentence translations, and explanations | Per-translation record + user default in DataStore | `fa` | `ar`, `fa`, `tr`, `es`, `en` |

### Why Separation Matters
- A Persian speaker can keep the **App Language** in English while learning **German** with **Persian** translations.
- A Spanish speaker can learn **English** with **Spanish** translations without changing any database table or UI screen.
- One vocabulary item (e.g., `"overwhelmed"` in `en`) can hold **multiple translations simultaneously** (`fa`, `ar`, `tr`, etc.) without overwriting prior translations.

---

## 2. Core Language Model (`core/common`)

Replace all hardcoded `persian*` fields with BCP 47 language-tagged models:

```kotlin
@JvmInline
value class LanguageCode(val tag: String) // BCP 47: "en", "fa", "ar", "es", "fr", "de", "tr", "ja"

enum class TextDirection { LTR, RTL }

data class LanguageInfo(
    val code: LanguageCode,
    val englishName: String,
    val nativeName: String,
    val direction: TextDirection,
    val scriptFamily: ScriptFamily, // LATIN, ARABIC_PERSIAN, CJK, CYRILLIC, etc.
)
```

### Refactoring Plan for Current Hardcoded Fields (Stage 2–3)

| Current Field (`model/Models.kt`) | Target Language-Aware Replacement |
|---|---|
| `VocabItem.persianMeaning` | `translations: List<Translation>` keyed by `(vocabId, targetLanguageCode)` |
| `WordDictionaryEntry.persianMeaning` | `TermLookupResult(sourceLanguage, targetLanguage, meaning, exampleSource, exampleTranslated)` |
| `SubtitleCue.persianText` | `SubtitleTranslation(cueId, targetLanguageCode, translatedText, explanationSource, explanationTarget)` |
| `ReviewDeckItem.persianMeaning` | `targetMeaning: String` + `targetLanguageCode: LanguageCode` |
| `AppSettings.showPersianTranslation` & `showPersianSubtitles` | **Single unified** `showTranslationSubtitle: Boolean` + `showSourceSubtitle: Boolean` |
| `AppSettings.translationLanguage: String` | `translationLanguage: LanguageCode` (default `LanguageCode("fa")`) |

---

## 3. UI Localization & Resource Strategy

1. **String Resources**:
   - Move all ~48 hardcoded UI literals and ~34 hardcoded `contentDescription` literals out of Kotlin files into `res/values/strings.xml`.
   - Use positional format arguments (`%1$s`, `%2$d`) instead of string concatenation so translated word orders work naturally.
   - Use Android `<plurals>` for counts (`1 word` vs `12 words`, `1 item ready` vs `16 items ready`).
2. **Per-App Language Support (Android 13+ & Backport)**:
   - Add `app/src/main/res/xml/locales_config.xml` listing supported app locales (initially `en`; add `fa`, `ar`, etc. as translations ship).
   - Reference `android:localeConfig="@xml/locales_config"` in `AndroidManifest.xml`.
   - Use `AppCompatDelegate.setApplicationLocales(...)` / `LocaleManager` when app-language switching is introduced in a future stage.
3. **No Language Names Hardcoded in Logic**:
   - Resolve display names from a central `SupportedLanguages` registry (`nativeName` + `englishName`).

---

## 4. Bidirectional Layout (RTL & LTR) Rules

Because LingoClip mixes **LTR learning content** (e.g., English) with **RTL translations** (e.g., Persian, Arabic) inside the same card:

- **App-level direction**: Keep `android:supportsRtl="true"`. Always use `start`/`end` padding and `Icons.AutoMirrored.*` icons (already adopted).
- **Per-field direction**: Generalize the existing `PersianText` composable into a reusable `LocalizedText(text, languageCode, style, color, textAlign)` composable that reads `languageInfo.direction` to apply `LayoutDirection.Rtl` or `LayoutDirection.Ltr` **per text block** — not globally!
- **Mixed BiDi strings**: Isolate embedded English quotes or IPA strings inside RTL explanations using Unicode bidi rules or separate Compose `Text` blocks so punctuation does not jump to the wrong side.
- **Word tokenization**: Build a `SentenceTokenizer` interface keyed by `learningLanguage`. Whitespace splitting works for Latin/Arabic/Cyrillic scripts, while future CJK languages (`ja`, `zh`) can plug in a dictionary/ICU `BreakIterator` tokenizer without altering the player UI.

---

## 5. Script-Aware Typography

Rename `PersianTitleStyle`, `PersianHeadlineStyle`, `PersianBodyStyle`, and `PersianLabelStyle` in `Type.kt` to script-aware roles (`RtlBodyStyle`, `ScriptTextStyles.forLanguage(code)`):

| Script Family | Recommended Font Family | Notes |
|---|---|---|
| Latin (`en`, `es`, `fr`, `de`, `tr`) | **Nunito** (`res/font/nunito.ttf`, bundled) | Approved primary brand font |
| Persian / Arabic (`fa`, `ar`) | **Vazirmatn** (`res/font/vazirmatn.ttf`, bundled) | Clean ligatures, taller line height (`1.6–1.7x`) |
| IPA Phonetics | **Red Hat Mono** (`res/font/red_hat_mono.ttf`, bundled) | Crisp phonetic glyphs |
| Future CJK (`ja`, `zh`, `ko`) | System fallback (`FontFamily.SansSerif`) or opt-in downloadable/pack fonts | Avoid bloating base APK with multi-MB CJK fonts |

---

## 6. Formatting & Locale-Aware Behavior

- Use `java.text.NumberFormat` / `Locale` for display numbers when the App Language supports native numerals (or keep Latin digits for technical timestamps `12:35` and playback speeds `1.0x` consistently).
- Keep search **case-insensitive and diacritic-tolerant** (e.g., future Arabic/Persian normalization helper mapping `ي→ی`, `ك→ک`, stripping optional diacritics/harakat where appropriate).
- Ensure review decks filter or group cleanly by `(learningLanguage, translationLanguage)` pair so a user studying two languages never sees mismatched quiz distractors.

---

## 7. Phased Rollout

- **Stage 1 (Current)**: Strategy documented.
- **Stage 2–3**: Refactor models, Room schema, DataStore, and `LocalizedText` composable to be language-code aware while shipping `en → fa` data only. Move remaining hardcoded UI strings into `strings.xml`.
- **Stage 6+**: Add UI language selector and additional translation/learning language packs without schema or screen rewrites.
