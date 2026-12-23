# Third-Party Notices

This document distinguishes original Kotlin code written for **Roamies Freefall (Android Edition)** from referenced desktop projects and third-party libraries.

## Referenced Projects & Concepts

| Project | How Referenced | License |
|---|---|---|
| **Roamies** (`KenKaiii/Roamies`) | Dark LED-panel visual identity (`#051214` / `#78FFE2`), companion/panel structure, memory & skills concepts | **GNU AGPL-3.0** (see `LICENSE`) |
| **Freefall** (`Skydive` folder tests) | Behavioral specification for `SafetyGate` name-floor, obfuscation normalization, `FrameGuard`, `FrameRing` deduplication, `fitSize`, and strict JSON validation | Re-implemented independently in Kotlin from accessible test behavior |

## Pinned Android & Kotlin Dependencies (`gradle/libs.versions.toml`)

| Library | Version | License |
|---|---|---|
| AndroidX Core KTX | `1.15.0` | Apache-2.0 |
| AndroidX Lifecycle (`runtime-ktx`, `viewmodel-compose`, `runtime-compose`) | `2.8.7` | Apache-2.0 |
| AndroidX Activity Compose | `1.9.3` | Apache-2.0 |
| Jetpack Compose BOM | `2024.12.01` | Apache-2.0 |
| Navigation Compose | `2.8.5` | Apache-2.0 |
| Material Icons Extended | `1.7.6` | Apache-2.0 |
| Kotlinx Coroutines | `1.9.0` | Apache-2.0 |
| Kotlinx Serialization JSON | `1.7.3` | Apache-2.0 |
| AndroidX Room (`runtime`, `ktx`, `compiler`, `testing`) | `2.6.1` | Apache-2.0 |
| AndroidX DataStore Preferences | `1.1.1` | Apache-2.0 |
| AndroidX Security Crypto | `1.1.0-alpha06` | Apache-2.0 |
| AndroidX WorkManager | `2.10.0` | Apache-2.0 |
| OkHttp & MockWebServer | `4.12.0` | Apache-2.0 |
| Google ML Kit Text Recognition | `16.0.1` | Google ML Kit Terms of Service |
| JUnit 4 | `4.13.2` | EPL-1.0 |
| AndroidX Test JUnit / Espresso | `1.2.1` / `3.6.1` | Apache-2.0 |

## Font Licenses (Optional — Not Bundled as Binaries)

No `.ttf` / `.woff2` binaries are bundled in this source ZIP; system `Monospace` and `SansSerif` are used by default. If you add the Roamies font stack manually to `app/src/main/res/font/`, comply with their licenses:

- **Doto** — SIL Open Font License 1.1
- **Martian Mono** — SIL Open Font License 1.1
- **Readex Pro** — SIL Open Font License 1.1

All trademarks belong to their respective owners.
