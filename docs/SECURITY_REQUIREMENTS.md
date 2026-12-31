# LingoClip — Security Requirements & Baseline (Stage 1)

**Status:** Security Baseline & Checklist (Stage 1 — No code/manifest changes made yet)  
**Important Note:** Having rules documented here does not make the app secure by itself. Every control below must be **implemented, verified, and re-tested** in the stage where the feature is built and before any public release.

---

## 1. Threat Model Summary

| Entry Point / Asset | Trust Level | Primary Risks | Planned Mitigation |
|---|---|---|---|
| Imported video files (`.mp4`, `.mkv`, etc.) | Untrusted user file | Broad storage abuse, revoked URIs, malformed codecs crashing player | Use SAF (`ACTION_OPEN_DOCUMENT`) with persistable read grants; catch Media3 `PlaybackException` gracefully |
| Imported subtitle files (`.srt`, `.vtt`) | Untrusted text file | Oversized files (OOM/DoS), invalid encodings, control chars, malicious markup (`<script>`, HTML tags) | Enforce max file size cap (e.g., 10 MB), stream-parse UTF-8, strip unsafe HTML/control chars, render via Compose `Text` (never `WebView`) |
| Local Room DB & DataStore | Internal app storage | Unauthorized access on unrooted devices (mitigated by OS sandbox), accidental cloud backup of temp data | Keep in internal storage (`no_backup` / `filesDir` / `databases`), define strict backup rules |
| Future Online Translation API | Untrusted network / external server | MITM, API key extraction from APK, malformed JSON, excessive retries/timeouts | HTTPS-only, backend proxy holds API keys, strict timeouts, bounded retries, schema validation |
| App Logs & Diagnostics | Device logcat / crash reports | Leaking user vocabulary, file paths, or future tokens | Strip debug logging in release builds; never log raw URIs, personal text, or tokens |
| Third-Party SDKs | External supply chain | Policy violations, excessive permissions, CVEs | Zero ads/AI/unnecessary SDKs; validate every coordinate via `dependency-advisor` (`restricted_check`) |

---

## 2. Android Permissions & Component Hygiene

- [ ] **Zero broad storage permissions**: Do **NOT** declare `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_VIDEO`, `READ_MEDIA_IMAGES`, or `MANAGE_EXTERNAL_STORAGE`.
- [ ] **Use Storage Access Framework (SAF)**:
  - Launch `ActivityResultContracts.OpenDocument()` filtered to `video/*` (or subtitle MIME types / `*/*` with extension & content validation).
  - Persist access via `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)` only.
  - Never request write permission to user media directories.
- [ ] **No unnecessary permissions**: For offline v1, declare **zero** runtime dangerous permissions. Add `INTERNET` only when implementing optional online translation in Stage 7.
- [ ] **Prohibited Play / Creator Program permissions**: Never introduce accessibility, notification listener, SMS, call log, package-query, or install-packages permissions.
- [ ] **Exported components review**:
  - Currently only `.MainActivity` has `android:exported="true"` (required for launcher `MAIN`/`LAUNCHER` intent filter).
  - Keep all future services, receivers, and content providers `android:exported="false"` unless strictly required.
  - Do not add arbitrary deep links or custom URL schemes without strict input validation.

---

## 3. Local Data Security & Backup Policy

- [ ] **Internal storage only**: Store Room database, DataStore preferences, and copied subtitle files inside `context.filesDir` / `context.databaseList()` (never external public storage).
- [ ] **File path confinement**: When saving imported subtitle copies or thumbnails into internal storage, generate safe UUID filenames (`"${uuid}.srt"`) instead of using untrusted display names from `ContentResolver` to prevent path traversal.
- [ ] **No sensitive data logging**: Do not call `Log.d`/`println` with subtitle content, vocabulary, user URIs, or future auth tokens. Wrap logging behind a `SafeLogger` that is a no-op in `release` builds.
- [ ] **Parameterized SQL only**: Use Room `@Query` bindings (`:param`) for all queries. Never build raw SQL strings by concatenating user search input.
- [ ] **Explicit Auto Backup & Device Transfer Rules** (fix current template TODOs in Stage 2):
  - **Include**: `database/lingoclip.db` (videos metadata, vocabulary, review history) and `datastore/user_preferences.preferences_pb` (language & playback settings).
  - **Exclude**: `cache/` (generated thumbnails, temp translation caches), `no_backup/` (device-specific SAF URI tokens if stored separately, future session tokens).
  - Note: Persisted SAF URIs may become invalid after restoring to a **new device**; design recovery UI ("Re-link video file") instead of crashing on `SecurityException`.
- [ ] **Encryption evaluation**:
  - For v1 offline-only (no passwords, financial data, health data, or auth tokens), **Android file-based encryption (FBE) + OS app sandbox** is sufficient and avoids SQLCipher APK bloat and performance overhead.
  - **Re-evaluate** encryption (e.g., Android Keystore + Tink / Encrypted storage) in future stages **if and when** user accounts, session tokens, or sensitive personal data are introduced.

---

## 4. Network Security (Future Online Stage Readiness)

- [ ] **HTTPS-only enforcement**: Add `app/src/main/res/xml/network_security_config.xml` setting `cleartextTrafficPermitted="false"` globally before enabling `INTERNET`.
- [ ] **No API keys inside the APK**: Translation provider keys (or any future external API credentials) must **never** be hardcoded, stored in `strings.xml`, or bundled in `BuildConfig` for public Play Store releases. Route future requests through a **secure LingoClip backend proxy**.
- [ ] **Timeouts & bounded retries**: Configure OkHttp with explicit `connectTimeout(15s)`, `readTimeout(20s)`, `writeTimeout(15s)` and limited exponential backoff only for idempotent `GET`/lookup requests on transient 5xx/network errors.
- [ ] **Safe HTTP logging**: Scope `okhttp3:logging-interceptor` strictly to `debugImplementation` and set `Level.NONE` in `release` builds; redact `Authorization` headers even in debug.
- [ ] **Response validation**: Parse responses strictly with `kotlinx.serialization` (`ignoreUnknownKeys = true`), validate non-blank fields, cap max response payload size, and never interpret remote text as HTML/JS or code.
- [ ] **Graceful offline degradation**: Always detect network absence and fall back cleanly to local cached data with a clear non-blocking message.

---

## 5. Application, Build & Supply-Chain Security

- [ ] **Remove unused SDKs**: Remove `firebase-ai`, `firebase-appcheck-recaptcha`, `firebase-appcheck-debug`, and unused `google-services`/`secrets` plugins in Stage 2 (reduces attack surface and APK size).
- [ ] **Dependency auditing**: Run `restricted_check` on every new/updated dependency; periodically review outdated libraries (e.g., upgrade OkHttp `4.10.0` → `4.12.0+` before enabling networking).
- [ ] **Release build hardening**:
  - Enable `isMinifyEnabled = true` and `isShrinkResources = true` in `release`.
  - Keep `proguard-rules.pro` minimal and explicitly scoped to Room, Kotlinx Serialization, Media3, and Hilt.
  - Keep `debuggable = false` in `release` (default).
  - Verify release signing credentials come exclusively from environment variables / CI secrets (never committed to Git).
  - Never modify or commit production upload keystores (`*.jks`, `*.keystore`).
- [ ] **Prevent Dynamic Code Loading (DCL)**: Never download and execute `.dex`, `.jar`, `.so`, or remote scripts.
- [ ] **Safe Web/URI handling**: Never render untrusted subtitle text inside `WebView`. Always bind text via native Compose `Text` composables.

---

## 6. Stage-by-Stage Security Verification Checklist

- **Stage 2 (Foundation)**: Verify unused Firebase/AI/debug-AppCheck SDKs removed, backup rules configured, `SafeLogger` in place, R8 test build succeeds.
- **Stage 3 (Room & DataStore)**: Verify parameterized queries, no sensitive logs, migration tests pass without data loss.
- **Stage 4–5 (SAF, Media3 & Subtitles)**: Test oversized/corrupt subtitle files, HTML-tag injection payloads (`<b>`, `<script>`), revoked SAF URI permissions, path traversal filenames (`../../evil.srt`).
- **Stage 7 (Optional Online)**: Verify `network_security_config.xml` blocks `http://`, no embedded API keys in decompiled APK (`strings`/`jadx`), debug HTTP interceptor absent from release classpath, malformed JSON handled safely.
- **Pre-Release (Stage 8)**: Full manifest audit, `release` AAB inspection, Privacy Policy & Play Data Safety consistency check.
