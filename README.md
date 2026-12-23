# Roamies Freefall (Android Edition)

**Roamies Freefall** is a native Kotlin & Jetpack Compose AI companion and privacy-first screen intelligence assistant for Android (`com.roamies.freefall`). It merges the dark LED-panel companion UX inspired by **Roamies** with the fail-closed **SafetyGate**, `FrameGuard`, `FrameRing`, and strict JSON validation principles documented in **Freefall**.

> **Status:** Complete Kotlin/Compose Android source project (Stages 1–12). Static validation passes with 0 errors across 56 JUnit tests. Cloud APK build runs via GitHub Actions (see [`BUILD_GUIDE.md`](BUILD_GUIDE.md)).

## Key Features

- **Home Dashboard (`HomeScreen`):** Companion LED status indicator, `GATE ON` badge, greeting/date, *New Chat*, *Voice*, and *Screen* quick actions, live Room metrics (active model, saved memories, tokens today, last latency), and recent conversations.
- **Multi-Provider AI Engine (`ModelScreen`):** Unified streaming `AiProvider` Flow interface supporting:
  - `DemoProvider` — 100% offline, zero API key required.
  - `GeminiProvider` — official Google Gemini SSE API (`x-goog-api-key` header).
  - `OpenRouterProvider` — HTTPS-only OpenRouter streaming.
  - `OllamaProvider` — local/self-hosted NDJSON streaming.
  - `OpenAICompatibleProvider` — custom gateways (LM Studio, llama.cpp, vLLM).
  - Built-in `EndpointValidator` and `ConnectionTester`.
- **Multi-Turn Chat (`ChatScreen`):** Streaming replies with **Stop generation** (preserving partial responses in Room), **Edit** user messages, **Regenerate** assistant replies, **Copy** messages & code blocks, native Markdown rendering (headings, lists, tables, code blocks), conversation history **Search / Archive / Delete**, and inline **Visual Answer Cards** (bar charts, timelines, checklists, interactive quizzes).
- **Unified Fail-Closed `SafetyGate`:** Enforces a mandatory confirmation floor for consequential labels (`delete`, `send`, `submit`, `pay`, `transfer`, `purchase`, `share`, `publish`), `HANDS_OFF` sensitive app blocklist, ANSI-C/zero-width obfuscation normalization, destructive shell-command blocking, strict JSON validation, and redacted audit logging.
- **Memory & Reminders (`MemoryScreen`):** Explicit user-approved persistent memories (`MemoryContentGuard` blocks secrets), search, category filters, **Forget Everything**, and one-time/recurring reminders (`DAILY`, `WEEKLY`, `WEEKDAYS`, `MONTHLY`) scheduled with `WorkManager` plus reboot/timezone rescheduling.
- **Native Voice Assistant (`VoiceControlSheet`):** Push-to-talk `SpeechRecognizer` and `TextToSpeech` with **English (`en-US`), Hindi (`hi-IN`), and Bengali (`bn-IN`)** selection, automatic fallback if a language pack is missing, speech-rate control, Stop Speaking, and `VoiceSpeechSanitizer` secret redaction.
- **Privacy-First Screen Helper (`ScreenHelperScreen`):** One-shot, user-consented `MediaProjection` capture, `fitSize` downscaling (`1280px` max long edge), bounded `FrameRing` deduplication, `FrameGuard`, on-device ML Kit OCR, sensitive-content hints, and mandatory review before sharing OCR text with any AI provider. Privileged `AccessibilityService` is intentionally omitted.
- **Abilities & Skills (`AbilitiesScreen`):** User-defined allowlisted workflows with `SkillValidator` shell blocking, enable/trust toggles, `SafetyGate`-gated execution, and live `TaskRunEntity` history.
- **Settings, Privacy, Diagnostics, About & Reset (`SettingsScreen`):** DataStore preferences, Privacy dashboard, redacted content-free diagnostics preview/copy, AGPL-3.0 & third-party license catalog, and confirmation-gated resets that preserve API keys unless explicitly cleared.

## Tech Stack

- **Language & UI:** Kotlin `2.1.0`, Jetpack Compose (BOM `2024.12.01`), Material 3, Navigation Compose `2.8.5`
- **Architecture:** MVVM + Clean Architecture, Coroutines & `Flow`, manual `AppContainer` DI
- **Storage & Security:** Room `2.6.1` (8 entities, 8 DAOs), DataStore `1.1.1`, AndroidX Security Crypto (`EncryptedSharedPreferences` / AES256-GCM)
- **Networking & Background:** OkHttp `4.12.0`, Kotlinx Serialization `1.7.3`, WorkManager `2.10.0`
- **On-Device OCR & Voice:** ML Kit Text Recognition `16.0.1`, Android `SpeechRecognizer` & `TextToSpeech`
- **Build Target:** `minSdk = 26` (Android 8.0), `compileSdk = 35`, `targetSdk = 35`, Java `17`, AGP `8.7.3`

## Screenshots

_Actual device screenshots will be added after the first cloud APK installation on Android hardware._

- Home Dashboard — pending device capture
- Multi-Turn Chat & Visual Cards — pending device capture
- Memory & Reminders — pending device capture
- Model & API Configuration — pending device capture
- Screen Helper & OCR Review — pending device capture

## Setup & Usage (Phone-First)

You do **not** need a PC or Android Studio to build an APK. Upload this project to a private or public GitHub repository and run the included `.github/workflows/android-build.yml` cloud workflow. Full step-by-step phone instructions are in [`BUILD_GUIDE.md`](BUILD_GUIDE.md).

### Optional Custom Fonts (SIL OFL 1.1)

The project compiles immediately using system `Monospace` and `SansSerif` fallbacks. To enable the original Roamies font aesthetic, place `doto.ttf`, `martian_mono.ttf`, and `readex_pro.ttf` in `app/src/main/res/font/` and update the `FontFamily` declarations in `app/src/main/java/com/roamies/freefall/ui/theme/Type.kt`.

## License

Roamies-derived concepts and design adaptations follow **GNU AGPL-3.0** — see [`LICENSE`](LICENSE) and [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
