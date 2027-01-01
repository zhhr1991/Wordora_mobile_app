# Wordora

Wordora is a free, offline-first Android application built with Kotlin, Jetpack Compose, and Material 3 for learning languages from local video files and subtitles.

## Key Capabilities (Stage 2)
- **Local Video Import & Playback**: Android Storage Access Framework (`OpenDocument`) with persistable read grants, cached thumbnails via `MediaMetadataRetriever`, and real playback with **AndroidX Media3 / ExoPlayer** (play/pause, seek, speed `0.5x–2.0x`, resume position, lifecycle handling, and missing-file re-link support).
- **Three Subtitle Acquisition Methods**:
  1. **External SRT & VTT** via SAF with UTF-8, UTF-8-BOM, UTF-16LE/BE, and Windows-1256 (legacy Persian) fallback, HTML/ASS stripping, primary + optional translation tracks, and timing offset adjustment (`-0.5s` / `+0.5s`).
  2. **Embedded Subtitle Tracks** inspected directly from the video container via Media3 `Tracks` (`C.TRACK_TYPE_TEXT`) with track selector UI and live `CueGroup` text display.
  3. **Hardcoded Subtitles via Offline OCR** using bundled on-device **Google ML Kit Latin Text Recognition** over frame-sampled lower video bands, deduplicated and presented in a Review & Edit sheet before saving.
- **Vocabulary & Spaced Repetition**: Local **Room** database (`wordora.db`, 11 normalized entities) storing Words, Phrases, and Sentences with manual creation/editing, bookmarking, search/filter/sort, on-device Android `TextToSpeech` pronunciation, and an SM-2-lite scheduler powering Flashcards, Quick Quiz, and Practice Again.
- **Multilingual Foundation & Privacy**: Independent `appLanguageCode`, `learningLanguageCode`, and `translationLanguageCode` persisted in **DataStore Preferences** with RTL/LTR rendering (`LocalizedText`). Strictly offline: zero ads, zero billing/IAP, zero cloud AI, zero accounts, zero broad storage permissions, and zero `INTERNET` permission.

## Architecture Notes
- **DI**: Uses a manual `AppContainer` (`core/AppContainer.kt`) initialized in `WordoraApplication` instead of Hilt for reliable compilation across Kotlin `2.4.21` / AGP `9.1.1` / KSP `2.3.14`.
- **Light Theme Only**: Preserves the approved Wordora Light Theme, Nunito / Vazirmatn / Red Hat Mono local typography, refined phone density, dark system bar icons on standard screens, and all 6 Video Player states (including landscape 64/36 split).
- **Package / Application ID**: Within the AI Studio environment, `namespace = "com.example"` and `applicationId = "com.aistudio.lingoclip.vrmkqp"` are preserved as required by the platform. For standalone Google Play publication, migrate `applicationId` to e.g. `com.wordora.app`.

## Known Limitations
- **On-device OCR**: ML Kit Text Recognition (`com.google.mlkit:text-recognition`) detects burned-in **Latin** text only, samples frames at a bounded interval (approximate timestamps), and requires user review/editing.
- **Embedded Bitmap Subtitles**: Text-based embedded tracks render interactively; bitmap tracks (PGS/DVB/VobSub) cannot be extracted as tappable text.
- **No Built-in Dictionary / Cloud Translation**: Wordora never fabricates definitions or IPA strings. Users attach translation subtitle tracks or edit meanings/notes manually.
- **No Live Emulator Verification Here**: Compilation and JVM/Robolectric unit tests run in the build container; real device testing is recommended for hardware codecs, SAF providers, ML Kit OCR speed, and TTS voices.

## Build & Test
```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```
