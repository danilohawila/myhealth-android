# MyHealth Android

Personal Android app built with **Kotlin + Jetpack Compose** and integrated with **Health Connect** (Samsung Health / Galaxy Watch), featuring an **AI Coach** for daily analysis of sleep, recovery, physical activity, and body composition.

## Features

- **Health Dashboard**: reads steps, distance, calories, sleep (duration and Deep/REM stages), heart rate (average/resting), HRV, SpO2, VO2 max, body composition (weight, body fat, lean mass, BMR), and hydration via Health Connect.
- **AI Coach**:
  - **Daily Briefing** with configurable windows (`1d`, `7d`, `14d`, `30d`), subjective check-in tags, and explicit separation between strength/resistance training and cardio/NEAT.
  - **Contextual Chat** with access to metrics from the selected window and local conversation history.
- **Workout Photo Logging (OCR)**: on-device text extraction via **Google ML Kit** from workout whiteboard photos, stored by date in **Room** and included in the AI Coach context.
- **In-App Updates**: check for and install new APKs directly from **GitHub Releases** in the *Config* tab.

## Privacy & Data Handling

- **100% local-first**: there is no custom backend, intermediary server, or telemetry. Your health data, chat history, workout notes, and settings are stored solely on your device (`Room` and `DataStore`).
- **BYOK (*Bring Your Own API Key*)**: AI analysis requests are sent directly from your device to the endpoint you configure (e.g., OpenCode Go) using your own API key.

## Medical Disclaimer

This application is intended solely for personal wellness and fitness tracking. **It does not provide medical advice, diagnosis, or treatment, and is not a substitute for professional medical care.**

## Build & CI

- **Requirements**: Android Studio / JDK 17 / Gradle 8.11.1 (`minSdk = 26`, `targetSdk = 35`).
- **GitHub Actions**: the [build-apk.yml](.github/workflows/build-apk.yml) workflow runs unit tests and builds the APK on `v*` tags or manual dispatch (`workflow_dispatch`), using a fixed signing keystore via GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).

## License

Distributed under the [MIT](LICENSE) License.
