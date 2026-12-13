# MyHealth Android

Personal Android app built with **Kotlin + Jetpack Compose** and integrated with **Health Connect** (Samsung Health / Galaxy Watch), featuring an **AI Coach** for daily analysis of sleep, recovery, physical activity, and body composition.

## Features

- **Health Dashboard**: reads steps, distance, calories, sleep (duration and Deep/REM stages), heart rate (average/resting), HRV, SpO2, VO2 max, body composition (weight, body fat, lean mass, BMR), hydration, Readiness & Alerts, 7-day trend sparklines, offline snapshot cache, Markdown report export, home screen widget, and pull-to-refresh via Health Connect.
- **AI Coach**:
  - **Daily Briefing** with configurable windows (`1d`, `7d`, `14d`, `30d`), subjective check-in tags, cancellable SSE streaming, briefing history, scheduled morning briefing notifications with run diagnostics, and explicit separation between strength/resistance training and cardio/NEAT.
  - **Contextual Chat** with access to metrics from the selected window, local conversation history, cancellable streaming, and copy/share actions.
- **Multimodal AI Media Attachments**: attach photos via camera or gallery (or add manual notes) in Briefing and Chat, with fullscreen lightbox preview, analyzed by multimodal AI and stored locally in **Room** with configurable retention (`7d` / `30d` / `90d`).
- **In-App Updates**: check for and install new APKs directly from **GitHub Releases** in the *Config* tab.

## Privacy & Data Handling

- **100% local-first**: there is no custom backend, intermediary server, or telemetry. Your health data, chat history, workout notes, and settings are stored solely on your device (`Room` and `DataStore`), with cloud backup and device-to-device transfer disabled, optional biometric/PIN lock (`FLAG_SECURE`), HTTPS endpoint validation, and full local data reset.
- **BYOK (*Bring Your Own API Key*)**: AI analysis requests are sent directly from your device to the endpoint you configure (e.g., OpenCode Go) using your own API key.

## Medical Disclaimer

This application is intended solely for personal wellness and fitness tracking. **It does not provide medical advice, diagnosis, or treatment, and is not a substitute for professional medical care.**

## Build & CI

- **Requirements**: Android Studio / JDK 17 / Gradle 8.11.1 (`minSdk = 26`, `targetSdk = 35`).
- **GitHub Actions**: the [build-apk.yml](.github/workflows/build-apk.yml) workflow runs unit tests and builds a minified, non-debuggable Release APK on `v*` tags or manual dispatch (`workflow_dispatch`), signed with a fixed keystore via GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`); the build fails if the signing secret is missing.

## License

Distributed under the [MIT](LICENSE) License.
