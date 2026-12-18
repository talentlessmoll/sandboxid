# SandboxID

Android privacy identity generator, encrypted credential vault, TOTP authenticator, and Android Autofill service built with Kotlin and Jetpack Compose.

## Features

- **Persona & Alias Generator (`GeneratorScreen`):** Generates disposable sandbox identities, usernames, emails, and strong passwords (`PersonaGenerator`).
- **Encrypted Vault (`VaultScreen`):** Stores saved identities and credentials locally using `HexVaultCrypto` and `VaultDatabase` (`VaultRepository`).
- **TOTP 2FA Support:** Built-in `TotpGenerator` for time-based one-time passcodes.
- **Android Autofill Integration:** `SandboxAutofillService` and `AutofillGenerateActivity` for filling or generating credentials directly inside other apps.
- **Quick Copy & Trial Reminders:** `QuickCopyTileService` (Quick Settings tile), notification copy actions (`CopyActionReceiver`), and `TrialReminderWorker` for expiring trial alerts.

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`
- **Architecture:** MVVM (`MainViewModel`), Room/SQLite vault storage, WorkManager, Android Autofill Framework

## Building

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Signed release APKs are built via GitHub Actions (`.github/workflows/android.yml`) using repository secrets (`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `HEXARO_KEYSTORE_BASE64`).
