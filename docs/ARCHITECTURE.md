# LingoClip — Architecture Blueprint (Stage 1)

**Status:** Proposal for Review & Approval  
**Architecture Style:** Clean Architecture + MVVM + Repository Pattern + Use Case Pattern + Unidirectional Data Flow (UDF)

---

## 1. Single-Module vs. Multi-Module Recommendation

**Recommendation: Start with a Single-Module (`:app`), Feature-Packaged Architecture** for Stage 2 through v1.0 release.

| Criterion | Single-Module (`:app`) | Multi-Module (`:core:*`, `:feature:*`) |
|---|---|---|
| Current project size | ~7.7k lines, 19 Kotlin files | Overkill below ~30–40k lines |
| Build speed & Gradle complexity | Fast, simple, easy for a learner | High boilerplate (convention plugins, API modules) |
| Refactoring velocity | Very fast while stabilizing domain & DB | Slower across module boundaries |
| Developer ergonomics | One source tree, clear package boundaries | Steeper learning curve for Kotlin learners |
| Future migration path | Easy to split later if packages stay decoupled | Already split |

**Guardrail:** Enforce strict **package-level dependency rules** inside `:app` so extracting Gradle modules later (e.g., `:core:database`, `:feature:player`) is mechanical if the team or codebase grows.

---

## 2. Proposed Project Structure

Adapted from the requested structure and aligned to LingoClip's needs:

```text
com.lingoclip                         (production namespace target; see Section 6 note)
│
├── LingoClipApplication.kt           # @HiltAndroidApp entry point
├── MainActivity.kt                   # Single Activity, edge-to-edge, NavHost host
│
├── core
│   ├── common                        # AppResult, AppError, DispatcherProvider, LanguageCode, extensions
│   ├── designsystem                  # Color, Type (script-aware), Shape, Theme, shared UI kit
│   ├── navigation                    # @Serializable Routes, BottomNavTab, LingoClipNavHost
│   ├── database                      # Room LingoClipDatabase, entities, DAOs, migrations
│   ├── datastore                     # DataStore Preferences wrapper & keys
│   ├── network                       # OkHttp/Retrofit factory (future stage), NetworkMonitor
│   ├── security                      # SafeLogger, FileValidator, UriPermissionHelper
│   └── platform                      # SAF picker contract, SRT/VTT parser, Media3 controller, TTS interface
│
├── data
│   ├── local                         # Local data source wrappers (Room, DataStore, app files)
│   ├── remote                        # Future remote translation/sync interfaces (unimplemented stubs)
│   ├── mapper                        # Entity <-> Domain <-> DTO mappers
│   └── repository                    # Concrete Repository implementations (offline-first)
│
├── domain
│   ├── model                         # Pure Kotlin models (Video, SubtitleCue, VocabItem, LanguagePair...)
│   ├── repository                    # Repository & Service interfaces (dependency inversion)
│   └── usecase                       # Focused single-responsibility business logic classes
│       ├── video                     # ImportVideoUseCase, AttachSubtitleUseCase, GetLibraryUseCase...
│       ├── subtitle                  # ParseSubtitleUseCase, FindActiveCueUseCase, TokenizeSentenceUseCase...
│       ├── vocabulary                # SaveVocabularyUseCase, SearchVocabularyUseCase, ToggleLearnedUseCase...
│       ├── review                    # BuildReviewDeckUseCase, RecordReviewOutcomeUseCase...
│       └── settings                  # ObserveSettingsUseCase, UpdateLanguageSettingsUseCase...
│
└── feature
    ├── home                          # HomeRoute, HomeScreen, HomeViewModel, HomeUiState, components/
    ├── videos                        # VideosRoute, VideosScreen, VideosViewModel, components/
    ├── vocabulary                    # VocabularyRoute, VocabularyScreen, VocabularyViewModel, components/
    ├── review                        # ReviewRoute, ReviewScreen, ReviewViewModel, components/
    ├── settings                      # SettingsRoute, SettingsScreen, SettingsViewModel, components/
    └── player                        # PlayerRoute, PlayerScreen, PlayerViewModel, PlayerUiState,
                                      # components/{PortraitPlayer,FullscreenOverlay,LandscapePanel,Panels}
```

### Package Dependency Rule (Strictly Enforced)

- `feature/*` → may depend on `domain/*`, `core/designsystem`, `core/common`, `core/navigation`.
  - **NEVER** import `data/*`, `core/database`, `core/network`, or Android Storage APIs directly.
- `domain/*` → pure Kotlin only (no Compose, no Room, no Retrofit, no Android `Context`).
- `data/*` → depends on `domain/*`, `core/database`, `core/datastore`, `core/network`, `core/common`.
- `core/*` → shared infrastructure; must **never** depend on `feature/*`.

---

## 3. High-Level Architecture Diagram

```text
+-----------------------------------------------------------------------+
|                       PRESENTATION LAYER (Compose)                    |
|   Home   |   Videos   |   Vocabulary   |   Review   | Settings |Player|
|   *Screen (Stateless UI)  <--- StateFlow<UiState> ---  *ViewModel     |
|   *Screen --- UI Events/Intents ---> *ViewModel                       |
+-----------------------------------+-----------------------------------+
                                    | calls suspend / Flow
                                    v
+-----------------------------------------------------------------------+
|                         DOMAIN LAYER (Pure Kotlin)                    |
|   Use Cases  (ImportVideo, SaveVocab, LookupTerm, BuildReviewDeck)    |
|   Domain Models  (Video, VocabItem, Translation, LanguageCode)        |
|   Repository & Service Interfaces  (TranslationService, TtsEngine...) |
+-----------------------------------+-----------------------------------+
                                    ^ implements (Dependency Inversion)
                                    |
+-----------------------------------------------------------------------+
|                            DATA LAYER                                 |
|   Repositories (Offline-First Coordinator & Single Source of Truth)   |
|   Mappers (Entity <-> Domain <-> DTO)                                 |
|   +-------------------------------+-------------------------------+   |
|   |   LOCAL DATA SOURCES (v1)     |  FUTURE REMOTE SOURCES (v2+)  |   |
|   |   - Room Database             |  - TranslationRemoteSource    |   |
|   |   - DataStore Preferences     |  - PronunciationRemoteSource  |   |
|   |   - SAF / Internal Files      |  - Auth & CloudSyncSource     |   |
|   |   - Offline SRT/VTT Parser    |  (Optional, never mandatory)  |   |
|   +-------------------------------+-------------------------------+   |
+-----------------------------------------------------------------------+
                                    |
+-----------------------------------------------------------------------+
|                 CORE & PLATFORM INFRASTRUCTURE                        |
|   Media3/ExoPlayer | SAF Picker | Coroutines Dispatchers | Security   |
|   Design System    | Navigation | SafeLogger | NetworkMonitor         |
+-----------------------------------------------------------------------+
```

---

## 4. Unidirectional Data Flow (UDF) Pattern

1. **State flows down**: Room / DataStore emit `Flow<Entity>` → Repository maps to `Flow<Domain>` → UseCase combines/filters → ViewModel exposes `StateFlow<FeatureUiState>` via `stateIn(SharingStarted.WhileSubscribed(5_000))`.
2. **Events flow up**: User taps a word, saves vocabulary, or toggles a setting → Composable invokes callback → ViewModel validates and calls UseCase → Repository updates Room/DataStore → new state emits automatically.
3. **One-shot UI effects** (snackbars, navigation triggers, permission errors): modeled via nullable event state cleared after consumption or `Channel`/`SharedFlow` collected safely with `Lifecycle.State.STARTED`.
4. **Canonical Screen State**:
   ```kotlin
   sealed interface UiLoadState<out T> {
       data object Loading : UiLoadState<Nothing>
       data class Success<T>(val data: T) : UiLoadState<T>
       data object Empty : UiLoadState<Nothing>
       data class Error(val error: AppError) : UiLoadState<Nothing>
   }
   ```

---

## 5. Offline-First & Future Online Services Readiness

### Core Rule
**Offline is the default and only required mode.** The app must import videos, parse subtitles, play video, select words/sentences, browse/search saved vocabulary, and run review sessions with **Airplane Mode ON**.

### Architectural Interfaces (Prepared Without Implementing Remote Backends)

| Interface (in `domain/repository`) | Offline Implementation (v1) | Future Online Implementation (v2+) |
|---|---|---|
| `TranslationService` | `LocalTranslationCacheService` (queries Room `translations` table & bundled demo/user-added entries) | `RemoteTranslationService` calling **LingoClip backend proxy** (API keys stay on server, never in APK) |
| `PronunciationService` | `AndroidTtsPronunciationService` (on-device `TextToSpeech` fallback) | `RemoteAudioPronunciationService` with local disk cache |
| `VideoRepository` | `LocalVideoRepository` (Room + SAF persistable URIs) | Same local store + optional metadata sync |
| `VocabularyRepository` | `LocalVocabularyRepository` (Room, SSOT) | Adds optional `CloudSyncCoordinator` (`dirty` / `updatedAt` timestamps) |
| `SubtitleParserService` | `LocalSubtitleParserService` (SRT, VTT on `Dispatchers.Default`) | Unchanged |
| `AuthRepository` | `LocalGuestMode` (no sign-in required) | Optional future account/sync opt-in |
| `BackupRepository` | Local export/import JSON backup (SAF) | Optional future cloud backup |

### Future Sync-Ready Metadata (Zero Backend Required Now)
Key user-authored tables (`videos`, `vocabulary_items`, `translations`, `review_history`) can optionally carry:
- `sync_id: String` (UUID string generated locally)
- `updated_at: Long` (epoch ms)
- `is_deleted: Boolean` (soft delete for conflict resolution)

---

## 6. Performance Guidelines

1. **Main-Thread Protection**: File parsing (SRT/VTT), disk IO, thumbnail extraction, database seeding, and large list sorting/filtering run on `Dispatchers.IO` or `Dispatchers.Default` — never on `Dispatchers.Main`.
2. **Compose Recomposition Hygiene**:
   - Mark UI state models immutable (`@Immutable` where needed).
   - Use `remember` / `derivedStateOf` for computed UI derivations (e.g., active subtitle cue lookup).
   - Provide stable `key = { it.id }` and `contentType` on all `LazyColumn` items.
   - Read rapidly changing playback progress inside isolated leaf composables (avoid recomposing the entire player screen every 100ms).
3. **Media3 / ExoPlayer Lifecycle**:
   - Create and retain player instance inside a lifecycle-aware controller (or scoped component), **never** inside a recomposable block without `remember`/`DisposableEffect`.
   - Pause playback on `ON_PAUSE`/`ON_STOP` as configured; call `player.release()` cleanly when leaving the player screen to prevent codec/surface leaks.
   - Keep subtitle polling throttled (e.g., event-driven cue boundaries or ~150–250ms tick only while `isPlaying == true`).
4. **Memory & Storage Hygiene**:
   - Stream large subtitle files line-by-line rather than loading unbounded strings into memory.
   - Use Coil's bounded memory/disk caches for thumbnails; never keep full-resolution bitmaps in ViewModel state.
   - Store generated thumbnails in `context.cacheDir` with size caps and clearable cache controls.
5. **Background Execution**:
   - Avoid background services for offline playback unless explicitly adding background audio later.
   - Use `WorkManager` only for deferrable maintenance tasks (e.g., orphan thumbnail cleanup).

---

## 7. Package & Namespace Migration Note

Currently, the AI Studio template uses:
- `namespace = "com.example"`
- `applicationId = "com.aistudio.lingoclip.vrmkqp"`

**Conflict & Recommendation:** Do **not** rename `namespace` or `applicationId` inside the AI Studio preview environment abruptly, as doing so can break platform preview compatibility. Instead:
- Organize new Stage 2+ packages cleanly under `com.example` OR plan a single dedicated one-time package rename (`com.example` → `com.lingoclip.app`) in Stage 2/8 when moving to the permanent Google Play Store repository. This decision is flagged in `DEVELOPMENT_ROADMAP.md` for your explicit approval.
