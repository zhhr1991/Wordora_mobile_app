# LingoClip — Local Database & Preferences Design (Stage 1)

**Status:** Schema Proposal (Stage 1 — No Room entities/DAOs implemented yet)  
**Storage Engines:**
- **Room (`lingoclip.db`, SQLite)** → relational user data (videos, subtitles, cues, vocabulary, translations, examples, pronunciations, review history).
- **DataStore Preferences (`user_preferences.preferences_pb`)** → lightweight key-value settings (languages, playback defaults, subtitle display preferences).

---

## 1. Design Principles

1. **Zero hardcoded language columns**: Never name columns `persian_meaning` or `english_text`. Use normalized `language_code` (BCP 47: `"en"`, `"fa"`, `"ar"`, `"es"`, etc.) rows/columns.
2. **Offline-first Single Source of Truth**: UI observes Room `Flow<T>` exclusively; writes run in `suspend` transactions.
3. **Referential integrity**: Enforce foreign keys with explicit `onDelete` actions (`CASCADE` or `SET_NULL`) so deleting a video never crashes or leaves corrupt subtitle rows—while **preserving** saved vocabulary even if its source video is removed (`SET_NULL`).
4. **Duplicate detection**: Add normalized unique composite indexes to prevent accidentally saving the same word twice for the same language pair.
5. **Migration safety**: Set `exportSchema = true` in production (`room.schemaLocation`), commit schema JSON files, write explicit `Migration` objects, and **never** use `fallbackToDestructiveMigration()` in release builds.
6. **Future sync readiness**: Optional `sync_id` (UUID), `updated_at` (epoch ms), and `is_deleted` columns let a future optional cloud sync plug in without destructive migrations.

---

## 2. Entity-Relationship Overview

```text
videos (1) ────────< (N) video_subtitle_tracks (N) >──────── (1) subtitle_files
                                                                     │ (1)
                                                                     ▼ (N)
                                                               subtitle_cues
                                                                     │
  ┌──────────────────────────────────────────────────────────────────┘
  │ (optional source cue SET_NULL)
  ▼
vocabulary_items (1) ───< (N) vocabulary_translations   [unique: vocab_id + target_lang + meaning_norm]
        │
        ├───< (N) vocabulary_examples                   [source + optional target_lang]
        ├───< (N) vocabulary_pronunciations             [unique: vocab_id + locale + accent]
        ├───< (1) learning_progress                     [SRS state, mastery, due date]
        └───< (N) review_history                        [attempt log & mode]

playback_positions (1) ──── (1) videos                  [CASCADE on video delete]
```

---

## 3. Proposed Room Schema (`version = 1`)

### 3.1 `videos`
Stores metadata and SAF URI references for locally imported videos.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID string, `sync_id`-ready) |
| `title` | `TEXT` | `NOT NULL` |
| `content_uri` | `TEXT` | `NOT NULL`, `UNIQUE` (persistable SAF URI) |
| `file_name` | `TEXT` | `NOT NULL` (sanitized display name) |
| `mime_type` | `TEXT` | `NOT NULL` (e.g., `"video/mp4"`) |
| `file_size_bytes` | `INTEGER` | `NOT NULL` |
| `duration_ms` | `INTEGER` | `NOT NULL` |
| `learning_language` | `TEXT` | `NOT NULL` (BCP 47, default `"en"`) |
| `thumbnail_path` | `TEXT` | `NULLABLE` (app internal cache path) |
| `subtitle_status` | `TEXT` | `NOT NULL` (`READY`, `NEEDED`, `MISSING`) |
| `viewing_progress` | `TEXT` | `NOT NULL` (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`) |
| `last_watched_at` | `INTEGER` | `NULLABLE` (epoch ms) |
| `added_at` | `INTEGER` | `NOT NULL` (epoch ms) |
| `updated_at` | `INTEGER` | `NOT NULL` (epoch ms) |
| `is_deleted` | `INTEGER` | `NOT NULL DEFAULT 0` |

**Indexes:** `UNIQUE(content_uri)`, `INDEX(viewing_progress)`, `INDEX(last_watched_at DESC)`, `INDEX(learning_language)`.

---

### 3.2 `playback_positions`
Separated from `videos` so frequent playback-position saves do not invalidate full video list rows unnecessarily.

| Column | Type | Constraints / Notes |
|---|---|---|
| `video_id` | `TEXT` | PK, FK → `videos.id` (`ON DELETE CASCADE`) |
| `position_ms` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `progress_percent` | `INTEGER` | `NOT NULL DEFAULT 0` (`0..100`) |
| `playback_speed` | `REAL` | `NOT NULL DEFAULT 1.0` |
| `updated_at` | `INTEGER` | `NOT NULL` |

---

### 3.3 `subtitle_files`
Represents an imported or attached subtitle file copied safely into app internal storage.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `internal_path` | `TEXT` | `NOT NULL`, `UNIQUE` (UUID filename in `filesDir/subtitles/`) |
| `original_file_name` | `TEXT` | `NOT NULL` |
| `format` | `TEXT` | `NOT NULL` (`SRT`, `VTT`, `ASS` future) |
| `language_code` | `TEXT` | `NOT NULL` (BCP 47, e.g., `"en"`, `"fa"`) |
| `content_hash` | `TEXT` | `NOT NULL` (SHA-256 for duplicate detection) |
| `cue_count` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `encoding` | `TEXT` | `NOT NULL DEFAULT 'UTF-8'` |
| `added_at` | `INTEGER` | `NOT NULL` |

**Indexes:** `INDEX(content_hash)`, `INDEX(language_code)`.

---

### 3.4 `video_subtitle_tracks`
Join table allowing **one video to have multiple subtitle tracks** (e.g., primary learning track `en`, secondary translation track `fa`, or alternate tracks) and supporting reuse/replacement cleanly.

| Column | Type | Constraints / Notes |
|---|---|---|
| `video_id` | `TEXT` | PK (composite), FK → `videos.id` (`ON DELETE CASCADE`) |
| `subtitle_file_id` | `TEXT` | PK (composite), FK → `subtitle_files.id` (`ON DELETE CASCADE`) |
| `track_role` | `TEXT` | `NOT NULL` (`PRIMARY_LEARNING`, `SECONDARY_TRANSLATION`, `ALTERNATE`) |
| `is_default` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `timing_offset_ms` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `attached_at` | `INTEGER` | `NOT NULL` |

**Indexes:** `INDEX(video_id, track_role)`, `INDEX(subtitle_file_id)`.

---

### 3.5 `subtitle_cues`
Parsed individual subtitle lines for fast binary/range lookup during playback and full-text searching.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `subtitle_file_id` | `TEXT` | `NOT NULL`, FK → `subtitle_files.id` (`ON DELETE CASCADE`) |
| `cue_index` | `INTEGER` | `NOT NULL` (`0, 1, 2, ...`) |
| `start_ms` | `INTEGER` | `NOT NULL` |
| `end_ms` | `INTEGER` | `NOT NULL` |
| `text` | `TEXT` | `NOT NULL` (sanitized plain text) |
| `normalized_text` | `TEXT` | `NOT NULL` (lowercased/trimmed for search) |

**Indexes:** `UNIQUE(subtitle_file_id, cue_index)`, `INDEX(subtitle_file_id, start_ms, end_ms)`.

---

### 3.6 `vocabulary_items`
Stores words, phrases, and full sentences saved by the user. Preserved even if the source video is deleted.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `source_language` | `TEXT` | `NOT NULL` (BCP 47, e.g., `"en"`) |
| `term` | `TEXT` | `NOT NULL` (display form, e.g., `"Overwhelmed"`) |
| `normalized_term` | `TEXT` | `NOT NULL` (lowercased, trimmed, punctuation stripped) |
| `category` | `TEXT` | `NOT NULL` (`WORD`, `PHRASE`, `SENTENCE`) |
| `part_of_speech` | `TEXT` | `NULLABLE` (e.g., `"adjective"`, `"verb"`, `"phrase"`) |
| `source_video_id` | `TEXT` | `NULLABLE`, FK → `videos.id` (`ON DELETE SET NULL`) |
| `source_video_title` | `TEXT` | `NULLABLE` (snapshot retained if video deleted) |
| `source_cue_id` | `TEXT` | `NULLABLE`, FK → `subtitle_cues.id` (`ON DELETE SET NULL`) |
| `source_timestamp_ms` | `INTEGER` | `NULLABLE` |
| `is_bookmarked` | `INTEGER` | `NOT NULL DEFAULT 1` |
| `notes` | `TEXT` | `NULLABLE` (user personal note) |
| `created_at` | `INTEGER` | `NOT NULL` |
| `updated_at` | `INTEGER` | `NOT NULL` |
| `is_deleted` | `INTEGER` | `NOT NULL DEFAULT 0` |

**Indexes:** `UNIQUE(source_language, normalized_term, category)` (duplicate prevention), `INDEX(category)`, `INDEX(is_bookmarked)`, `INDEX(created_at DESC)`, `INDEX(source_video_id)`.

---

### 3.7 `vocabulary_translations`
Supports **multiple translation languages** and multiple meanings/senses per vocabulary item.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `vocab_id` | `TEXT` | `NOT NULL`, FK → `vocabulary_items.id` (`ON DELETE CASCADE`) |
| `target_language` | `TEXT` | `NOT NULL` (BCP 47, e.g., `"fa"`, `"ar"`, `"es"`) |
| `meaning` | `TEXT` | `NOT NULL` |
| `explanation` | `TEXT` | `NULLABLE` (beginner-friendly usage note in target language) |
| `source_type` | `TEXT` | `NOT NULL` (`LOCAL_USER`, `BUNDLED_SAMPLE`, `REMOTE_CACHE`) |
| `is_primary` | `INTEGER` | `NOT NULL DEFAULT 1` |
| `updated_at` | `INTEGER` | `NOT NULL` |

**Indexes:** `INDEX(vocab_id, target_language)`, `UNIQUE(vocab_id, target_language, meaning)`.

---

### 3.8 `vocabulary_examples`
Stores contextual example sentences with optional translations in any target language.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `vocab_id` | `TEXT` | `NOT NULL`, FK → `vocabulary_items.id` (`ON DELETE CASCADE`) |
| `source_language` | `TEXT` | `NOT NULL` |
| `example_text` | `TEXT` | `NOT NULL` |
| `target_language` | `TEXT` | `NULLABLE` |
| `translated_text` | `TEXT` | `NULLABLE` |
| `origin` | `TEXT` | `NOT NULL` (`VIDEO_CONTEXT`, `DICTIONARY`, `USER`) |
| `sort_order` | `INTEGER` | `NOT NULL DEFAULT 0` |

**Indexes:** `INDEX(vocab_id, target_language)`.

---

### 3.9 `vocabulary_pronunciations`
Decouples phonetic transcriptions (IPA) and optional audio references from the base word so accents (US/UK) and future languages are cleanly modeled.

| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `vocab_id` | `TEXT` | `NOT NULL`, FK → `vocabulary_items.id` (`ON DELETE CASCADE`) |
| `language_code` | `TEXT` | `NOT NULL` |
| `region_accent` | `TEXT` | `NULLABLE` (e.g., `"en-US"`, `"en-GB"`) |
| `ipa` | `TEXT` | `NULLABLE` (e.g., `"/ˌoʊvərˈwelmd/"`) |
| `cached_audio_path` | `TEXT` | `NULLABLE` (internal cache; clearable) |
| `updated_at` | `INTEGER` | `NOT NULL` |

**Indexes:** `UNIQUE(vocab_id, language_code, region_accent)`.

---

### 3.10 `learning_progress` & `review_history`
Separates current spaced-repetition (SRS) state from append-only review attempt history.

**`learning_progress`**
| Column | Type | Constraints / Notes |
|---|---|---|
| `vocab_id` | `TEXT` | PK, FK → `vocabulary_items.id` (`ON DELETE CASCADE`) |
| `status` | `TEXT` | `NOT NULL` (`NEW`, `LEARNING`, `LEARNED`, `NEEDS_PRACTICE`) |
| `ease_factor` | `REAL` | `NOT NULL DEFAULT 2.5` (SM-2 ready) |
| `interval_days` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `repetition_count` | `INTEGER` | `NOT NULL DEFAULT 0` |
| `next_review_at` | `INTEGER` | `NULLABLE` (epoch ms) |
| `last_reviewed_at` | `INTEGER` | `NULLABLE` (epoch ms) |

**Indexes:** `INDEX(status)`, `INDEX(next_review_at)`.

**`review_history`**
| Column | Type | Constraints / Notes |
|---|---|---|
| `id` | `TEXT` | PK (UUID) |
| `vocab_id` | `TEXT` | `NOT NULL`, FK → `vocabulary_items.id` (`ON DELETE CASCADE`) |
| `practice_mode` | `TEXT` | `NOT NULL` (`FLASHCARDS`, `QUICK_QUIZ`, `PRACTICE_AGAIN`) |
| `outcome` | `TEXT` | `NOT NULL` (`CORRECT`, `HARD`, `WRONG`, `SKIPPED`) |
| `reviewed_at` | `INTEGER` | `NOT NULL` (epoch ms) |

**Indexes:** `INDEX(vocab_id, reviewed_at DESC)`, `INDEX(reviewed_at DESC)`.

---

### 3.11 Optional `translation_cache` (Stage 7 Ready)
Caches lookups (local/future remote) with clearable size tracking so Settings "Clear Translation Cache" removes **only** `translation_cache` while keeping `vocabulary_items` & `vocabulary_translations` safe!

| Column | Type | Constraints / Notes |
|---|---|---|
| `cache_key` | `TEXT` | PK (`"$sourceLang|$targetLang|$normalizedText"`) |
| `source_language` | `TEXT` | `NOT NULL` |
| `target_language` | `TEXT` | `NOT NULL` |
| `source_text` | `TEXT` | `NOT NULL` |
| `translated_text` | `TEXT` | `NOT NULL` |
| `metadata_json` | `TEXT` | `NULLABLE` (IPA, POS, example JSON) |
| `expires_at` | `INTEGER` | `NOT NULL` (epoch ms) |
| `byte_size` | `INTEGER` | `NOT NULL` (for accurate Storage UI) |

---

## 4. DataStore Preferences Schema (`user_preferences`)

| Key | Type | Default | Replaces |
|---|---|---|---|
| `app_language` | `String` | `"en"` | New (future localization) |
| `learning_language` | `String` | `"en"` | New (multilingual) |
| `translation_language` | `String` | `"fa"` | `AppSettings.translationLanguage` |
| `theme_mode` | `String` | `"LIGHT"` | `AppSettings.themeMode` (Light only in v1) |
| `show_source_subtitle` | `Boolean` | `true` | `AppSettings.showEnglishSubtitles` |
| `show_translation_subtitle` | `Boolean` | `true` | Unifies duplicate `showPersianTranslation` + `showPersianSubtitles` |
| `remember_last_position` | `Boolean` | `true` | `AppSettings.rememberLastPosition` |
| `auto_pause_after_subtitle` | `Boolean` | `false` | `AppSettings.autoPauseAfterSubtitle` |
| `pause_on_word_selection` | `Boolean` | `true` | `AppSettings.pauseOnWordSelection` |
| `default_playback_speed` | `Float` | `1.0f` | `AppSettings.defaultPlaybackSpeed` |
| `subtitle_text_size` | `String` | `"MEDIUM"` | `AppSettings.subtitleTextSize` |
| `subtitle_backdrop_style` | `String` | `"DARK_BACKDROP"` | `AppSettings.subtitleBackdropStyle` |
| `daily_review_goal` | `Int` | `15` | `MockReview.DAILY_GOAL` |

---

## 5. Migration & Backup Safety Policy

1. Enable `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` and `exportSchema = true` in Stage 3.
2. Check exported JSON schemas into version control (`app/schemas/`).
3. Write **explicit Room `Migration(from, to)`** (or verified `AutoMigration` for simple additive columns) for every schema increment.
4. Cover every migration with a Robolectric/Room migration test verifying zero row loss and preserved foreign keys.
5. Never enable `fallbackToDestructiveMigration()` in `release` builds.
