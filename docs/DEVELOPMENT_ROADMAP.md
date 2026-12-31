# LingoClip — Step-by-Step Development Roadmap (Stage 1)

**Status:** Awaiting Approval before starting Stage 2  
**Guiding Rule:** Each stage must build cleanly (`compile_applet`), pass its unit/Robolectric tests, preserve all previously approved UI layouts and behaviors, and respect fixed product decisions (100% free, no ads/IAP, no AI, offline-first).

---

## Stage Overview

```text
[Stage 1] Audit, Specs & Architecture Docs   <-- COMPLETED (awaiting approval)
    │
[Stage 2] Technical Foundation & Refactor    (Deps cleanup, DI, packages, i18n cleanup, DataStore)
    │
[Stage 3] Local Database & Repositories      (Room schema v1, DAOs, migrations, SeedData, Repos)
    │
[Stage 4] Local Media Import & Playback      (SAF video picker, Media3/ExoPlayer, lifecycle, positions)
    │
[Stage 5] Subtitle Engine & Word Interaction (SRT/VTT parser, sync engine, tokenizer, save flow)
    │
[Stage 6] Vocabulary, Review & Polish        (Real SRS review, stats, search/sort, empty/error states)
    │
[Stage 7] Optional Online Services           (HTTPS backend proxy for translation/audio — optional)
    │
[Stage 8] Hardening & Google Play Release    (R8, security audit, AAB signing, Play Store listing)
```

---

## Detailed Stages

### Stage 1 — Audit, Planning & Foundation Docs ✅ (Current)
- Complete inspection of files, Gradle config, manifest, dependencies, mock code, and Stitch designs.
- Deliver `docs/` suite (`PROJECT_AUDIT`, `TECHNICAL_SPECIFICATION`, `ARCHITECTURE`, `SECURITY_REQUIREMENTS`, `MULTILINGUAL_STRATEGY`, `DATABASE_DESIGN`, `DEVELOPMENT_ROADMAP`).
- **Exit Gate:** User reviews and approves decisions in Section "Open Questions for Approval" below.

### Stage 2 — Project Foundation & Clean Architecture Refactor
- Remove unused excluded SDKs (`firebase-ai`, `firebase-appcheck-*`, `google-services`, `secrets` if moving outside AI Studio preview; keep AI Studio compatibility if still previewing here).
- Add Kotlinx Serialization (and Hilt if confirmed compatible with Kotlin `2.4.21`, else manual `AppContainer`).
- Enable `datastore-preferences` and implement `UserPreferencesDataSource` (unifying `showPersian*` duplicate toggles into `showTranslationSubtitle`).
- Configure `backup_rules.xml`, `data_extraction_rules.xml`, `locales_config.xml`, `Theme.LingoClip`, and `SafeLogger`.
- Introduce `core/`, `domain/`, `data/`, `feature/` package layout (single module `:app`).
- Split monolithic `LingoClipViewModel` into per-feature ViewModels and split oversized screens (>500 lines) while keeping visual output identical.
- Refactor `Models.kt` to language-aware domain models (`LanguageCode`, `LocalizedText`, etc.).
- Migrate Navigation Compose to `@Serializable` type-safe routes.
- Move remaining hardcoded UI strings and `contentDescription` literals to `res/values/strings.xml`.
- Fix `selectCurrentSentence()` landscape bug, save/unsave sync bug, and Light-only Theme display conflict.
- **Exit Gate:** App compiles, looks identical to approved Stitch design, settings persist across restarts, ViewModel & Navigation unit tests pass.

### Stage 3 — Room Database & Offline Repositories
- Implement Room `LingoClipDatabase` (schema v1 from `docs/DATABASE_DESIGN.md`) with `exportSchema = true`.
- Implement DAOs, foreign keys, unique indexes, and mappers.
- Implement offline-first `VideoRepository`, `SubtitleRepository`, `VocabularyRepository`, `ReviewRepository`, `SettingsRepository`.
- Add optional first-run sample seed data (toggleable / removable for clean production install).
- Write Robolectric DB & repository tests (`@Config(sdk = [36])`), including duplicate detection and cascade/SET_NULL checks.
- **Exit Gate:** All saved vocabulary, progress, and video metadata survive process restarts and pass DB test suite.

### Stage 4 — Local Video Import & Media3 Playback
- Add `androidx.media3:media3-exoplayer` and `media3-ui` (`1.6.1`).
- Implement SAF video picker (`ActivityResultContracts.OpenDocument("video/*")`) with persistable read URI permissions (`takePersistableUriPermission`).
- Generate & cache lightweight video thumbnails safely in `cacheDir` (off main thread).
- Implement Media3 player controller with proper lifecycle handling (pause/resume, rotation, release on exit, `PlaybackException` handling, revoked-URI "Re-link video" UX).
- Replace mock video surface and mock `formatMockTime()` in `VideoPlayerScreen` with real duration, seek, playback speed (`0.5x–2.0x`), and persisted playback positions.
- **Exit Gate:** Real local MP4/MKV files play smoothly across all 6 portrait/landscape player states with accurate resume position.

### Stage 5 — Real Subtitle Import, Parsing & Synchronization
- Build streaming, size-capped, main-thread-safe SRT & WebVTT parser (`Dispatchers.Default`) with HTML-tag stripping and UTF-8 / BOM handling.
- Attach primary learning subtitle + optional secondary translation subtitle via SAF.
- Synchronize active cue with Media3 position (event-driven / throttled polling), supporting timing offset adjustment and auto-pause after subtitle.
- Implement pluggable `SentenceTokenizer` interface (Latin/Arabic/Cyrillic word splitter; CJK-ready).
- Connect word/sentence tap directly to `VocabularyRepository` + local `TranslationService` cache + on-device `TextToSpeech` pronunciation fallback.
- **Exit Gate:** Real bilingual `.srt`/`.vtt` files sync accurately; tapping any word/sentence saves cleanly into Room with duplicate prevention.

### Stage 6 — Vocabulary, Spaced Repetition Review & Accessibility Polish
- Connect Home stats directly to real Room aggregate queries (remove `HOME_BASE_SAVED_*` offsets).
- Implement real SM-2–style spaced repetition scheduling in `ReviewRepository` across the 3 approved modes (**Flashcards**, **Quick Quiz**, **Practice Again**).
- Add real search/sort/filter backed by parameterized Room queries (case-insensitive & diacritic-tolerant).
- Complete Storage & Data screen with real computed sizes (internal subtitles, thumbnails, cache) and working Clear Cache action.
- Add TalkBack audit, font-scaling checks (up to 1.3–2.0x), and large-screen/foldable layout verification.
- **Exit Gate:** Full offline learning loop works end-to-end with zero mock data dependencies.

### Stage 7 — Optional Online Services (Strictly Non-Mandatory)
- **Prerequisite:** Backend proxy built externally so zero API keys ship in the APK.
- Add `INTERNET` permission + `network_security_config.xml` (`cleartextTrafficPermitted="false"`).
- Enable upgraded `OkHttp 4.12.0` + `Retrofit 2.12.0` (`logging-interceptor` debug-only).
- Implement `RemoteTranslationService` (backed by `translation_cache`) and optional `RemotePronunciationService` with strict offline fallback.
- Update Privacy Policy & Google Play Data Safety form to reflect optional network lookup.
- **Exit Gate:** App works identically in Airplane Mode; online lookups cache locally and degrade gracefully on timeout/errors.

### Stage 8 — Security Hardening, QA & Google Play Store Release
- Switch to final production `applicationId` (e.g., `com.lingoclip.app`) in standalone release repo before first Play upload.
- Enable `isMinifyEnabled = true` and `isShrinkResources = true` with tuned `proguard-rules.pro`.
- Verify zero secrets, zero debug interceptors, zero prohibited permissions in merged `release` manifest.
- Run full regression suite, device compatibility QA (API 24 to latest), memory/ANR profiling, and generate signed release `.aab` via Play App Signing.
- Complete store listing, screenshots, content rating, Privacy Policy, and Data Safety declarations.

---

## Open Questions for Approval Before Starting Stage 2

Please confirm your preferences on these **5 decisions** before I modify any code:

1. **Package & `applicationId` timing**: Should we keep `namespace = "com.example"` and `applicationId = "com.aistudio.lingoclip.vrmkqp"` while iterating inside AI Studio (and rename to `com.lingoclip.app` at release), or rename immediately?
2. **Firebase/AI template cleanup**: Should Stage 2 remove `firebase-ai`, `firebase-appcheck-*`, `google-services`, and `secrets` from `app/build.gradle.kts` now? *(Note: `metadata.json`'s platform key must remain untouched while hosted inside AI Studio.)*
3. **JSON & Serialization library**: Do you approve standardizing on **Kotlinx Serialization** and removing unused **Moshi** dependencies?
4. **Dependency Injection**: Do you approve **Hilt (via KSP)** with fallback to a lightweight manual **`AppContainer`** if Hilt lags behind Kotlin `2.4.21` compatibility?
5. **Initial sample data & Theme selector**:
   - Should fresh installs include optional toggleable sample demo content until the user imports their first video, or start empty with a friendly onboarding state?
   - In **Settings → Appearance**, should we hide the unapproved `Dark` / `System` buttons for v1.0 and show a clean read-only `Light` badge until a dark theme is designed and approved?
