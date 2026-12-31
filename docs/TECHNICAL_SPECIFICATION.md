# LingoClip — Technical Specification (Stage 1)

**Status:** Proposal for Review & Approval (Stage 1 — No code or dependency changes made yet)  
**Product Constraints:** Android-only • Native Kotlin + Jetpack Compose • 100% Free (No ads/IAP/billing) • Offline-First • Zero AI Features • Google Play Store target

---

## 1. Final Recommended Technology Stack

| Layer / Concern | Selected Technology | Rationale |
|---|---|---|
| Language | **Kotlin `2.4.21`** | Already configured in project; null-safety, coroutines, data/sealed classes |
| Build System | **Gradle `9.3.1` + AGP `9.1.1` + KSP `2.3.14`** | Already configured; KSP replaces deprecated KAPT for Room & Hilt |
| UI Toolkit | **Jetpack Compose (BOM `2026.06.01`) + Material 3** | Native declarative UI matching Stitch design tokens |
| Navigation | **Navigation Compose `2.8.9` + Kotlinx Serialization** | Type-safe `@Serializable` routes with proper back-stack handling |
| Architecture | **ViewModel + Lifecycle Runtime Compose `2.8.7` + StateFlow** | Unidirectional data flow with `collectAsStateWithLifecycle()` |
| Async / Concurrency | **Kotlin Coroutines `1.10.2`** | Main-safe IO and structured concurrency |
| Local Relational DB | **Room `2.7.0` (KSP)** | Reactive `Flow<T>` queries, compile-time SQL verification, migrations |
| Local Preferences | **DataStore Preferences `1.1.7`** | Replaces SharedPreferences for settings & language preferences |
| Video Playback | **AndroidX Media3 / ExoPlayer `1.6.1`** | Official modern Android media player with subtitle & speed control |
| Dependency Injection | **Hilt `2.56.2` + `hilt-navigation-compose 1.2.0` (KSP)** | Standard Android DI; simplifies testing and swapping local/remote sources |
| Background Work | **WorkManager `2.10.1`** | Deferred/optional tasks (e.g., subtitle indexing, future optional cache sync) |
| Serialization | **Kotlinx Serialization JSON `1.8.1`** | Faster, smaller, zero-reflection alternative to Moshi; unifies Nav + JSON |
| Networking (Future) | **Retrofit `2.12.0` + OkHttp `4.12.0`** | Deferred until online translation stage; `logging-interceptor` debug-only |
| Image Loading | **Coil Compose `2.7.0`** | Lightweight Compose image loader for video thumbnails / frame previews |
| Testing | **JUnit `4.13.2`, Robolectric `4.16.1`, Compose UI Test, Coroutines Test `1.10.2`** | Fast local JVM tests without requiring an emulator or ADB |

> **Why Kotlinx Serialization instead of Moshi?**  
> The template currently includes `moshi-kotlin` + `converter-moshi`, while Navigation Compose type-safe routes and modern Kotlin codebases standardize on `kotlinx-serialization`. Selecting Kotlinx Serialization removes duplicate reflection/codegen libraries and reduces APK size. Final removal of Moshi should be confirmed before Stage 2.

> **Why NOT include Firebase / AI / Billing / Ads SDKs?**  
> Fixed requirements explicitly exclude AI, subscriptions, IAP, billing, and advertising. Removing `firebase-ai`, `firebase-appcheck-*`, and unused `google-services` shrinks the APK, removes unnecessary transitive permissions/SDK surfaces, and keeps the app truly offline-first and privacy-minimal.

---

## 2. Compatible Dependency Version Matrix

All recommended coordinates below were validated via `dependency-advisor` (`restricted_check`) with **`"allowed": true`** (zero Play Store release blocks, policy violations, ad SDK flags, or restricted permission flags).

### 2.1 Existing Active Dependencies (Audit Result)

| Coordinate | Version | `restricted_check` | Stage 2 Action |
|---|---|---|---|
| `androidx.core:core-ktx` | `1.18.0` | `allowed: true` | **Keep** |
| `androidx.activity:activity-compose` | `1.10.1` | `allowed: true` | **Keep** |
| `androidx.navigation:navigation-compose` | `2.8.9` | `allowed: true` | **Keep** (migrate to type-safe routes) |
| `androidx.room:room-runtime` / `room-ktx` | `2.7.0` | `allowed: true` | **Keep** (implement DB in Stage 3) |
| `androidx.datastore:datastore-preferences` | `1.1.7` | `allowed: true` | **Enable** (currently commented out) |
| `io.coil-kt:coil-compose` | `2.7.0` | `allowed: true` | **Keep** |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | `1.10.2` | `allowed: true` | **Keep** |
| `org.robolectric:robolectric` | `4.16.1` | `allowed: true` | **Keep** (pin tests to `@Config(sdk = [36])`) |
| `com.squareup.retrofit2:retrofit` | `2.12.0` | `allowed: true` | **Defer / Keep commented** until online stage |
| `com.squareup.okhttp3:okhttp` | `4.10.0` | `allowed: true` | **Upgrade to `4.12.0`** when enabling online stage |
| `com.squareup.okhttp3:logging-interceptor` | `4.10.0` | `allowed: true` | **Move to `debugImplementation` & upgrade to `4.12.0`** |
| `com.squareup.moshi:moshi-kotlin` / `converter-moshi` | `1.15.2` / `2.12.0` | `allowed: true` | **Remove** if adopting Kotlinx Serialization |
| `com.google.firebase:firebase-ai` | `16.0.0` | `allowed: true` | **Remove** (AI explicitly excluded) |
| `com.google.firebase:firebase-appcheck-recaptcha` | `18.0.0` | `allowed: true` | **Remove** (unused without Firebase) |

### 2.2 Proposed New Dependencies (Add Only in Their Target Stage)

| Coordinate | Recommended Version | `restricted_check` | Target Stage | Reason |
|---|---|---|---|---|
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.8.1` | `allowed: true` | Stage 2 | Type-safe navigation & local/future JSON parsing |
| `com.google.dagger:hilt-android` (+ `hilt-compiler` via KSP) | `2.56.2` | `allowed: true` | Stage 2 | Dependency injection across layers |
| `androidx.hilt:hilt-navigation-compose` | `1.2.0` | `allowed: true` | Stage 2 | `hiltViewModel()` integration with NavHost |
| `androidx.media3:media3-exoplayer` | `1.6.1` | `allowed: true` | Stage 4 | Local video playback engine |
| `androidx.media3:media3-ui` | `1.6.1` | `allowed: true` | Stage 4 | Surface/PlayerView integration for Compose |
| `androidx.work:work-runtime-ktx` | `2.10.1` | `allowed: true` | Stage 5+ | Optional background indexing/cleanup jobs |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | `allowed: true` | Stage 7 (Online) | Security-updated HTTP client (HTTPS only) |
| `com.squareup.okhttp3:logging-interceptor` | `4.12.0` | `allowed: true` | Stage 7 (Online) | `debugImplementation` only |

> **Version Alignment Note (AGP `9.1.1` / Kotlin `2.4.21`):**  
> Before adding Hilt (`2.56.2`) or Kotlinx Serialization plugin in Stage 2, verify plugin compatibility against Kotlin `2.4.21` and KSP `2.3.14`. If Hilt reports a Kotlin metadata mismatch, align `org.jetbrains.kotlin:kotlin-metadata-jvm` to `2.4.21` in `app/build.gradle.kts`, or fall back to a lightweight manual `AppContainer` DI pattern until the Hilt release explicitly supports Kotlin `2.4.21`.

> **Dependency Discipline Rule:** Do **not** add `media3`, `retrofit`, `okhttp`, or `work-runtime-ktx` before the stage that actually uses them.

---

## 3. Coding Standards & Conventions

1. **Naming**: `PascalCase` for classes/composables, `camelCase` for functions/properties, `UPPER_SNAKE_CASE` for compile-time constants, `snake_case` for XML resources and `Modifier.testTag(...)` IDs.
2. **File Size Target**: Keep Kotlin files focused and ideally under **400–500 lines**. Split large screens into Screen (stateless UI + state holder) + Components (`*Card`, `*Sheet`, `*Controls`).
3. **Immutable State**: Expose read-only `StateFlow<UiState>` using immutable `data class` snapshots and `sealed interface` for Loading / Empty / Success / Error states.
4. **No Hardcoded User Text**: Place all labels, buttons, empty/error states, and accessibility `contentDescription` strings in `res/values/strings.xml`.
5. **No Business Logic in Composables**: Composables only render state and emit intents/callbacks (`onAction`).
6. **Error Handling**: Return typed `AppResult<T>` (`Success`, `Error(AppError)`) from repositories and use cases; avoid silently swallowing exceptions or crashing on malformed subtitle/media files.
7. **No Secrets or Global Mutable State**: Zero API keys in source or APK; zero global singletons holding `Activity` or `Context` references.
8. **English Identifiers & Comments**: All packages, types, methods, variables, tests, and code comments must be written in clear, beginner-friendly English.
9. **Design System Compliance**: Never hardcode hex colors inside Composables; always reference `MaterialTheme.colorScheme` or approved design tokens in `core/designsystem`.

---

## 4. Google Play Readiness Checklist

| Item | Current State | Required Before Play Store Release |
|---|---|---|
| **Application ID** | `com.aistudio.lingoclip.vrmkqp` (AI Studio preview ID) | Register permanent production ID (e.g., `com.lingoclip.app`) before first upload; never change after publishing |
| **App Title** | `LingoClip` (9 chars) | Compliant (`<= 30` chars, no emojis, all-caps, or buzzwords) |
| **Versioning** | `versionCode = 1`, `versionName = "1.0"` | Adopt SemVer (`1.0.0`) + strictly incrementing `versionCode` per upload |
| **Build Variants** | `debug` / `release` configured | Keep separate signing, `isMinifyEnabled = true`, `isShrinkResources = true`, no debug logging in `release` |
| **Release Signing** | Env-var keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) | Enable **Play App Signing** with protected upload key stored outside Git |
| **AAB Format** | Not yet generated for release | Build via `./gradlew :app:bundleRelease` and verify bundle size |
| **Target SDK** | `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` | Verify against Play Console minimum target API level at launch time |
| **Permissions** | Zero dangerous permissions declared | Keep SAF zero-permission workflow (`OpenDocument` + persistable URI permissions) — avoid `READ_MEDIA_VIDEO` / `MANAGE_EXTERNAL_STORAGE` |
| **Dynamic Code Loading** | None | Maintain prohibition: never download/execute external `.dex`, `.jar`, or `.so` |
| **Ads & Monetization** | None | Maintain 100% free, zero-ad policy (Creator Program compliant) |
| **Privacy Policy** | Not authored yet | Publish hosted Privacy Policy URL stating offline-first local processing and future optional translation behavior |
| **Data Safety Form** | Not completed | Declare zero data collection/sharing for offline v1; update accurately before adding any online service |
| **Compatibility Testing** | None on physical devices yet | Test on Android 7.0 (API 24) through latest Android, compact/large phones, foldables, tablets, RTL locales |
| **Stability / ANR** | Not benchmarked | Monitor Play Console Android Vitals (crash rate `< 1.09%`, ANR rate `< 0.47%`) |
| **Store Listing** | Not prepared | Prepare screenshots (portrait & landscape player), feature graphic, short/full descriptions, content rating (Everyone / Education) |

---

## 5. Testing & Quality Strategy

Because automated verification runs in a cloud container without an emulator or ADB, **local JVM testing with Robolectric** is the primary automated testing layer alongside manual QA on physical devices before release.

| Test Type | Tooling | Scope & Target Coverage |
|---|---|---|
| **Unit Tests** | JUnit 4 + Coroutines Test | Subtitle parsers (SRT/VTT), timestamp math, word tokenization, spaced-repetition scheduling, duplicate detection, input validation |
| **Use Case Tests** | JUnit 4 + Fake Repositories | Filtering, sorting, saving/unsaving words & sentences, language-fallback resolution |
| **Repository Tests** | JUnit 4 + Fake DAOs / DataSources | Offline-first fallback, error mapping, cache invalidation, transaction consistency |
| **Database Tests** | Room Testing + Robolectric (`@Config(sdk = [36])`) | Schema creation, foreign keys, cascades, unique indexes, search queries, and **every** migration path (`1 -> 2`, etc.) |
| **ViewModel Tests** | JUnit 4 + `MainDispatcherRule` + Turbine/StateFlow | All UI state transitions including all 6 Video Player states, error states, and settings persistence |
| **Compose UI Tests** | Robolectric + `compose-ui-test-junit4` | Critical user journeys using `Modifier.testTag(...)` + `waitForIdle()`: tabs, filters, save word/sentence, review flow, settings switches, RTL layout checks |
| **Navigation Tests** | Robolectric + `TestNavHostController` | Tab switching state restoration, back stack from Player/Settings, fullscreen exit behavior |
| **File Access Tests** | Unit + Fake `ContentResolver` + Manual Device QA | SAF URI persistence, revoked-permission recovery, malformed/empty/huge SRT & UTF-8 BOM handling, non-MP4 error states |
| **Playback & Subtitle Sync Tests** | Manual Device QA + Unit timing tests | Media3 lifecycle (background/foreground, rotation, headset unplug), speed changes (`0.5x–2.0x`), seek accuracy, cue boundary sync |
| **Security Tests** | Static review + `restricted_check` + Manual QA | Manifest exported components, backup rules, log stripping in release, malformed subtitle XSS/control-char sanitization, HTTPS-only network config |
| **Performance Tests** | Baseline Profiles (future) + Manual Profiler QA | 10k-row vocabulary LazyColumn scroll jank, long subtitle file parsing off main thread, memory leak checks (player release) |
| **Regression Gate** | CI / Pre-merge checklist | **No existing working screen or test may break**; run `./gradlew :app:testDebugUnitTest` + `compile_applet` on every stage |
