# Munshi Manpower App

Offline-first Android app for recording daily manpower attendance, sharing
WhatsApp reports, and exporting TXT, CSV, and JSON files.

## Build

Use JDK 17 and Android SDK 34. From the repository root, run:

```sh
gradle :app:assembleDebug
```

The debug APK is written to
`app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions also builds the debug APK on pushes to `main` and on manual
workflow runs. Download it from the workflow run's **Artifacts** section.