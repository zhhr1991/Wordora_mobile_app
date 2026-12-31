# LingoClip — Existing Project Audit (Stage 1)

**Audit Date:** 2026-12-30  
**Stage:** 1 — Audit, Architecture Planning & Technical Foundation (No feature implementation performed)  
**Target Platform:** Native Android (Kotlin + Jetpack Compose + Material 3)  
**Build Status Verified:** Last verified `compile_applet` succeeded with no errors (zero code modifications made in Stage 1).

---

## 1. Executive Summary

LingoClip already has a polished, working **static-mock frontend prototype** built natively in Kotlin and Jetpack Compose with Material 3, faithful to the 14 Google Stitch HTML design exports in `/design/`. It implements all four bottom-navigation tabs (`Home`, `Videos`, `Words`, `Review`), the secondary `Settings` screen (Light Theme only), and a single reusable `VideoPlayerScreen` supporting all six portrait and landscape UI states.

However, because the project originated from an AI Studio starter template and was built directly as a UI prototype, it is **not yet structured for long-term offline-first production development**. It currently has:
- **Zero separation** between Presentation, Domain, and Data layers (one monolithic 622-line `LingoClipViewModel` backed by static Kotlin objects).
- **Unused template dependencies & plugins** that directly conflict with the fixed product decisions (specifically `firebase-ai`, `firebase-appcheck-*`, `google-services`, and `secrets` plugin).
- **Hardcoded Persian-only data models** (`persianMeaning`, `persianText`, `showPersianTranslation`) that block multilingual expansion.
- **No persistence layer** (Room and DataStore are not yet wired), no real media/subtitle engines, and no automated business-logic or UI test coverage beyond starter placeholders.

---

## 2. Existing Project Inventory

### 2.1 Core Build & Platform Configuration

| Setting | Current Value | Source File |
|---|---|---|
| Root project name | `LingoClip` | `settings.gradle.kts` |
| Modules | Single module (`:app`) | `settings.gradle.kts` |
| Gradle Wrapper | `9.3.1` (`gradle-9.3.1-bin.zip`) | `gradle/wrapper/gradle-wrapper.properties` |
| Android Gradle Plugin (AGP) | `9.1.1` | `gradle/libs.versions.toml` |
| Kotlin (Compose plugin) | `2.4.21` (built-in AGP Kotlin support) | `gradle/libs.versions.toml` |
| KSP | `2.3.14` | `gradle/libs.versions.toml` |
| Compose BOM | `2026.06.01` | `gradle/libs.versions.toml` |
| `namespace` | `com.example` | `app/build.gradle.kts` |
| `applicationId` | `com.aistudio.lingoclip.vrmkqp` | `app/build.gradle.kts` |
| `compileSdk` / `targetSdk` | `37` (minor API level 0) | `app/build.gradle.kts` |
| `minSdk` | `24` (Android 7.0 Nougat) | `app/build.gradle.kts` |
| `versionCode` / `versionName` | `1` / `"1.0"` | `app/build.gradle.kts` |
| Java compatibility | `JavaVersion.VERSION_11` | `app/build.gradle.kts` |
| `isMinifyEnabled` (release) | `false` | `app/build.gradle.kts` |
| `isCrunchPngs` (release) | `false` | `app/build.gradle.kts` |
| `nonTransitiveRClass` | `true` | `gradle.properties` |
| Configuration cache / build cache | Both `true` | `gradle.properties` |
| Kotlin compiler strategy | `in-process` | `gradle.properties` |
| Robolectric SDK pin | `36` (`robolectric 4.16.1`) | `app/src/test/resources/robolectric.properties` |

### 2.2 Active vs. Commented Dependencies (`app/build.gradle.kts`)

| Category | Dependency | Version | Status | Notes |
|---|---|---|---|---|
| **UI / Compose** | `compose-bom` | `2026.06.01` | Active | Material 3, UI, graphics, icons-core, icons-extended, tooling |
| **AndroidX** | `core-ktx`, `activity-compose`, `lifecycle-*` | `1.18.0`, `1.10.1`, `2.8.7` | Active | Appropriate and current |
| **Navigation** | `navigation-compose` | `2.8.9` | Active | Uses string routes (not type-safe `@Serializable` yet) |
| **Images** | `coil-compose` | `2.7.0` | Active | Used only for local `R.drawable.*` thumbnails |
| **Coroutines** | `kotlinx-coroutines-core` / `android` | `1.10.2` | Active | Required |
| **Database** | `room-runtime`, `room-ktx`, `ksp(room-compiler)` | `2.7.0` | Active (unused) | Pre-configured in template; no `@Entity`/`@Dao`/`@Database` yet |
| **Preferences** | `datastore-preferences` | `1.1.7` | Commented out | Should be enabled in Stage 2 |
| **Networking** | `retrofit`, `okhttp`, `logging-interceptor`, `converter-moshi`, `moshi-kotlin`, `ksp(moshi-kotlin-codegen)` | `2.12.0`, `4.10.0`, `1.15.2` | Active (unused) | Premature & outdated OkHttp `4.10.0`; `logging-interceptor` is in `implementation` instead of `debugImplementation` |
| **Firebase / AI** | `firebase-bom`, `firebase-ai`, `firebase-appcheck-recaptcha`, `firebase-appcheck-debug` | `35.1.0` | Active (unused) | **CONFLICTS with Stage 1 fixed decisions** (AI excluded; debug App Check in release classpath) |
| **Plugins** | `google-services`, `secrets` | `4.5.0`, `2.0.1` | Active (unused) | Template remnants; unnecessary for offline-first zero-API-key client |
| **Testing** | `junit`, `robolectric`, `compose-ui-test-junit4`, `kotlinx-coroutines-test`, `androidx-test-*`, `espresso-core` | `4.13.2`, `4.16.1`, BOM, `1.10.2` | Active | Starter template tests only |
| **Missing** | Media3/ExoPlayer, Hilt, WorkManager, Kotlinx Serialization | — | Not in catalog | Needed in upcoming stages |

### 2.3 Kotlin Source Files Inventory (19 files, 7,689 lines)

| File | Lines | Current Role | Assessment |
|---|---:|---|---|
| `ui/screens/VideoPlayerScreen.kt` | 1,632 | Unified 6-state player UI | **Too large**; split by state/panel in Stage 2+ |
| `ui/screens/VocabularyScreen.kt` | 835 | Word/phrase list, search, filter, detail modal | **Oversized**; extract card/filter/sheet components |
| `ui/screens/SettingsScreen.kt` | 784 | Light theme settings, pickers, dialogs | **Oversized**; extract reusable preference rows |
| `ui/screens/ReviewScreen.kt` | 678 | Review overview + 3-mode session UI | **Oversized**; extract session overlay |
| `state/LingoClipViewModel.kt` | 622 | God ViewModel for every screen | **Architectural smell**; split per feature |
| `ui/screens/VideosScreen.kt` | 561 | Video library, filters, menu, rename dialog | **Slightly oversized**; extract card/sheet |
| `ui/components/PlayerPanels.kt` | 529 | Word/sentence panels & bottom sheets | Split into focused files as player grows |
| `ui/components/CommonComponents.kt` | 505 | Shared UI kit + bottom nav bar | Good foundation; split `BottomNavBar` & badges |
| `ui/screens/HomeScreen.kt` | 429 | Home dashboard | Clean, well-sized |
| `MainActivity.kt` | 242 | Entry point, `NavHost`, `Scaffold`, `Snackbar` | Clean; update theme name and move `LingoClipApp` |
| `data/MockSubtitles.kt` | 179 | 3 cues + 14-word dictionary | Prototype seed only |
| `model/Models.kt` | 174 | All enums & data models | **Hardcoded Persian fields**; refactor in Stage 2 |
| `ui/theme/Type.kt` | 132 | Nunito, Vazirmatn, Red Hat Mono scales | Rename `Persian*` styles to script-aware names |
| `data/MockVocabulary.kt` | 119 | 7 vocab items + base stat offsets | Prototype seed only |
| `data/MockVideos.kt` | 72 | 5 videos with bundled drawable refs | Reuses thumbnail for 2 distinct items |
| `ui/theme/Theme.kt` | 61 | Light-only M3 scheme, shapes, spacing | Solid foundation; preserve palette |
| `data/MockReview.kt` | 56 | 3-item review deck + constants | Prototype seed only |
| `navigation/LingoClipRoutes.kt` | 53 | String routes + `BottomNavTab` enum | Migrate to `@Serializable` routes |
| `ui/theme/Color.kt` | 26 | Stitch color palette tokens | Exact match; preserve |

### 2.4 Assets & Design References

- **Design Exports (`/design/`)**: 15 files (`prompt.txt` + 14 Stitch HTML files covering Home, My Videos, My Vocabulary, Review & Practice, Settings, and all Video Player portrait/landscape variants). Note: `prompt.txt` originally targeted React Native/Expo; this project is confirmed **native Kotlin + Jetpack Compose**.
- **Fonts (`app/src/main/res/font/`)**: Locally bundled `nunito.ttf`, `vazirmatn.ttf`, `red_hat_mono.ttf` (no network dependency).
- **Drawables (`app/src/main/res/drawable/`)**: Custom adaptive launcher icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_lingoclip_fg_*.jpg`) and 4 bundled sample video thumbnails (`img_thumb_*.jpg`).
- **Tests**: Only template `ExampleUnitTest.kt` (`assertEquals(4, 2 + 2)`) and `ExampleRobolectricTest.kt` (checks non-blank `app_name`). No `androidTest` customization.

---

## 3. Current Architecture Assessment

| Architectural Criterion | Current Status | Gap |
|---|---|---|
| Clean Architecture (Presentation / Domain / Data / Core) | Not implemented | Single flat `com.example.*` package with UI directly consuming `MockSubtitles` & `LingoClipUiState` |
| MVVM & Unidirectional Data Flow | Partial | Uses `StateFlow` + `collectAsStateWithLifecycle()`, but one shared ViewModel manages every feature |
| Repository Pattern | Missing | No repository interfaces or implementations |
| Use Case Pattern | Missing | Business rules (filtering, saving, word lookup, review progress) live inside ViewModel |
| Dependency Injection | Missing | No Hilt or manual `AppContainer`; default `viewModel()` factory |
| Offline-First Persistence | Missing | All edits are lost on process death / app restart |
| Multilingual Readiness | Weak | Hardcoded `persianMeaning`, `persianText`, `showPersian*`; ~48 hardcoded UI text literals + ~34 hardcoded `contentDescription` literals |
| Security & Backup Hygiene | Incomplete | Template `backup_rules.xml`, `data_extraction_rules.xml` (`TODO`), `isMinifyEnabled = false`, no `network_security_config.xml` |
| Test Coverage | Minimal | 2 template placeholder tests only |

---

## 4. Identified Technical & Security Problems

### Priority 1 — High (Conflicts with Fixed Requirements or Security/Release Risk)
1. **Excluded AI & Firebase SDKs active in `app/build.gradle.kts`**: `platform(libs.firebase.bom)`, `firebase-ai`, `firebase-appcheck-recaptcha`, and `firebase-appcheck-debug` are compiled into the app even though AI is explicitly excluded. Furthermore, `firebase-appcheck-debug` is in `implementation` (meaning it would ship in release builds) instead of `debugImplementation`.
2. **Unused `google-services` & `secrets` Gradle plugins**: Applied in `app/build.gradle.kts` with `googleServices.missing.passthrough=true`, adding unnecessary build complexity and signaling an unused secrets/API-key workflow.
3. **Outdated OkHttp `4.10.0` & release-scoped `logging-interceptor`**: Both are declared in `implementation` even though no network calls exist. Logging interceptors risk leaking sensitive headers/bodies if enabled in release builds.
4. **Release shrinking/obfuscation disabled**: `isMinifyEnabled = false` in `release` build type, leaving unused code, larger APK/AAB size, and unobfuscated class structure.
5. **Unconfigured Auto Backup rules**: `android:allowBackup="true"` points to template `backup_rules.xml` and `data_extraction_rules.xml` (containing only `TODO`/comments), which means future local caches, temporary media URIs, or sensitive prefs could be backed up indiscriminately.
6. **Hardcoded Persian-only schema and UI flags**: `Models.kt` embeds `persianMeaning`, `persianText`, `showPersianTranslation`, and `showPersianSubtitles`, directly violating the mandatory multilingual requirement.
7. **Package & Application ID mismatch for Play Store**: `namespace = "com.example"` and `applicationId = "com.aistudio.lingoclip.vrmkqp"` are AI Studio defaults. While `applicationId` must remain stable in AI Studio preview, a clean production package (`com.lingoclip.*`) must be planned before first Google Play Store publication.

### Priority 2 — Medium (Correctness, Maintainability & UX Consistency)
8. **Monolithic `LingoClipViewModel` (622 lines)** and oversized screens (`VideoPlayerScreen.kt` 1,632 lines, `VocabularyScreen.kt` 835 lines, `SettingsScreen.kt` 784 lines, `ReviewScreen.kt` 678 lines) hinder readability and increase recomposition blast radius.
9. **Save/unsave inconsistency in `LingoClipViewModel`**: `toggleSaveSelectedWord()` and `toggleSaveCurrentSentence()` add an item to `vocabItems` when saving, but only remove the key from `savedWordKeys` / `savedSentenceIds` when un-saving—leaving orphaned entries in the vocabulary list.
10. **Duplicate/ambiguous subtitle toggles in `AppSettings`**: Both `showPersianTranslation` and `showPersianSubtitles` exist. `SettingsScreen` renders two separate switches, `VideoPlayerScreen` reads only `showPersianTranslation`, and `LingoClipViewModel` computes `subtitlesEnabled = showEnglishSubtitles || showPersianSubtitles`.
11. **`selectCurrentSentence()` drops landscape mode**: Both branches of its `when` expression return `PlayerUiState.SENTENCE_SELECTED`, discarding landscape context.
12. **Hardcoded mock dashboard offsets & storage numbers**: `HOME_BASE_SAVED_WORDS = 128`, `HOME_BASE_SAVED_PHRASES = 24`, `"245 MB"`, `"2 MB"`, `"8 MB"`, and `formatMockTime()`'s hardcoded `1450`s duration create divergence between mock data and displayed stats.
13. **Direct coupling from UI to mock data**: `VideoPlayerScreen` calls `MockSubtitles.cues` and `MockSubtitles.lookupWord(...)` directly instead of reading state from the ViewModel/Domain layer.
14. **Theme selector conflict in `SettingsScreen`**: Shows `Light`, `Dark`, `System` options even though only Light Theme is approved for the initial release.
15. **Hardcoded user-facing strings & content descriptions**: 48 hardcoded text literals (`Text("...")` / `text = "..."`) and 34 hardcoded `contentDescription` literals exist alongside 40 `stringResource(...)` calls, blocking localization.

### Priority 3 — Low (Polish & Cleanup)
16. **Template theme name**: `Theme.MyApplication` is still referenced in `AndroidManifest.xml` and `res/values/themes.xml`.
17. **String-based Navigation routes**: `LingoRoutes` uses raw strings rather than type-safe `@Serializable` destinations.
18. **Duplicate sample thumbnail**: `vid_ep01` and `vid_conv_needed` in `MockVideos.kt` reuse `img_thumb_conversation_ep01_1798645576727`. Timestamped asset filenames should be cleaned up to semantic names (`img_thumb_conversation_ep01.jpg`, etc.).
19. **Platform metadata note**: `metadata.json` carries `"MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"` from the AI Studio platform template. **Conflict note:** AI features are excluded from LingoClip. Keep this field untouched inside AI Studio (required by the platform runtime), confirm zero Gemini/AI code exists, and omit it from standalone Play Store builds/repos.
20. **Unused test files / missing tests**: `ExampleUnitTest.kt` tests `2 + 2 == 4`; `ExampleRobolectricTest.kt` tests only `app_name`. Note also `minSdk`/`targetSdk` vs Robolectric `4.16.1` SDK `36` pin.

---

## 5. File Disposition Plan (Preserve / Modify / Add)

### Preserve (Do Not Delete or Redesign)
- `/design/*` — Approved Google Stitch HTML exports and `prompt.txt` reference archive.
- `app/src/main/res/font/{nunito,vazirmatn,red_hat_mono}.ttf` — Bundled fonts.
- `app/src/main/res/drawable/ic_launcher_*.xml`, `ic_lingoclip_fg_*.jpg`, `mipmap-*/ic_launcher*.png` — Custom adaptive launcher icon.
- `app/src/main/java/com/example/ui/theme/Color.kt` — Approved Light Theme palette tokens.
- `app/src/main/java/com/example/ui/theme/Theme.kt` — M3 Light color scheme, shapes, and spacing tokens.
- `app/src/main/res/values/strings.xml` — Existing string keys (expand, do not discard).
- `gradle/wrapper/*` and AI Studio `signingConfigs` in `app/build.gradle.kts` (while developing in AI Studio).

### Modify in Stage 2+ (After Approval)
- `gradle/libs.versions.toml` — Add Media3, Hilt, WorkManager, Kotlinx Serialization; upgrade OkHttp; remove unused Firebase/AI/Camera/Location entries when approved.
- `app/build.gradle.kts` — Remove `firebase-ai`, `firebase-appcheck-*`, unused plugins (`google-services`, `secrets` if moving off AI Studio); enable DataStore; configure R8 for release; scope `logging-interceptor` to `debugImplementation` (once networking is needed).
- `app/src/main/AndroidManifest.xml` — Rename `Theme.MyApplication` → `Theme.LingoClip`, add `android:localeConfig` and `android:networkSecurityConfig` (for future online stage).
- `app/src/main/res/xml/backup_rules.xml` & `data_extraction_rules.xml` — Define explicit Room DB / DataStore include/exclude rules.
- `app/src/main/res/values/themes.xml` — Rename style to `Theme.LingoClip`.
- `app/proguard-rules.pro` — Add keep rules for Room, Kotlinx Serialization, Media3, and Hilt.
- `model/Models.kt` — Refactor hardcoded Persian fields to language-aware domain models (`LanguageCode`, `LocalizedText`, etc.) while keeping UI visual parity.
- `state/LingoClipViewModel.kt` — Decompose into per-feature ViewModels (`HomeViewModel`, `VideosViewModel`, `VocabularyViewModel`, `ReviewViewModel`, `SettingsViewModel`, `PlayerViewModel`).
- `navigation/LingoClipRoutes.kt` — Migrate to `@Serializable` type-safe routes.
- `ui/screens/*.kt` — Split oversized files (>500 lines), replace hardcoded strings/content descriptions with `strings.xml`, remove `MockSubtitles` direct reads from `VideoPlayerScreen`, preserve exact approved Stitch visual layout.

### Add in Stage 2+ (After Approval)
- `core/` package: `common` (`AppResult`, `DispatcherProvider`, `LanguageCode`), `designsystem`, `navigation`, `database` (`LingoClipDatabase`, DAOs, entities, migrations), `datastore` (`UserPreferencesDataSource`), `network` (interface contracts + future Retrofit/OkHttp module), `security` (`UriPermissionManager`, `InputValidator`, safe logging wrapper), `platform` (`SafDocumentPicker`, `SubtitleFileParser`, `TtsEngine` interface).
- `domain/` package: pure Kotlin models, repository interfaces, and focused Use Cases.
- `data/` package: local data sources, stubbed/disabled remote translation interface, mappers, repository implementations.
- `app/src/main/res/xml/network_security_config.xml` — HTTPS-only policy for future remote services.
- `app/src/main/res/xml/locales_config.xml` — Per-app language configuration (`en`, future `fa`, etc.).
- Comprehensive Robolectric + JUnit test suites in `app/src/test/`.
