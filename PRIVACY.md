# Privacy Policy — Roamies Freefall (Android Edition)

**Effective Date:** December 2026

Roamies Freefall is a local-first Android application with **no developer-operated backend servers, no analytics, and no telemetry**.

## 1. Data Stored Locally on Your Device

Everything below stays inside the app's private storage on your device (`android:allowBackup="false"`):

- **Chats & Messages (`Room`):** Saved locally so you can search, edit, regenerate, archive, or delete them.
- **Approved Memories (`Room`):** Only facts you explicitly approve are persisted. `MemoryContentGuard` performs best-effort checks to reject passwords, API keys, and bearer tokens.
- **Reminders & Skills (`Room`):** Stored locally; reminders are scheduled with Android `WorkManager`.
- **Usage & Audit Logs (`Room`):** Content-free token counts, latency metrics, and redacted `SafetyGate` decisions (`textLen=N` only — never raw typed text or secrets).
- **Preferences (`DataStore`):** Non-secret settings (voice language, speech rate, appearance, privacy toggles).
- **API Credentials (`Android Keystore`):** Stored exclusively in `EncryptedSharedPreferences` (`AES256-SIV` keys / `AES256-GCM` values). Never stored in Room, DataStore, or diagnostic logs.

## 2. External AI Providers

- In **Offline Demo** mode (`DemoProvider`), **zero data leaves your device**.
- When you explicitly select **Google Gemini**, **OpenRouter**, or a custom **OpenAI-compatible / Ollama** server, your chat messages (and any OCR text you explicitly check and approve to share) are sent directly from your phone to that configured endpoint under that provider's own privacy policy.
- Roamies Freefall never silently switches providers or sends your prompts to a different endpoint.

## 3. Voice Input & Text-to-Speech

- Voice input uses Android's `SpeechRecognizer` via **explicit push-to-talk only**. There is no continuous/hidden background listening and raw audio is not saved by the app.
- Spoken replies use Android's `TextToSpeech` with `VoiceSpeechSanitizer`, which strips obvious API keys, tokens, passwords, and code blocks before speaking aloud.

## 4. Screen Capture & On-Device OCR

- Screen Helper runs strictly as a **user-initiated, one-shot `MediaProjection` foreground service** requiring explicit Android system consent each session.
- A persistent notification with a **Stop Capture** action is shown while active.
- Screenshots stay strictly in bounded memory (`FrameRing`), are never written to disk, and are immediately cleared when capture ends.
- OCR runs on-device via Google ML Kit Text Recognition. Extracted text is shown for your review and is **never uploaded automatically**.
- **Limitation:** Android automatically blanks `FLAG_SECURE` windows (banking, DRM, system prompts), and automated secret/password-hint detection is best-effort — always review extracted text before sharing.

## 5. Diagnostics & Deletion Controls

- **Diagnostics Export:** Generates a redacted preview containing only app/Android versions, active provider type, permission status, and counts — zero API keys, prompts, OCR text, screenshots, or reminder notes.
- **Deletion:** Use **Settings → Reset** to clear appearance, preferences, chats, approved memories, full local data, or saved API keys separately with explicit confirmation. Uninstalling the app deletes all local storage.
