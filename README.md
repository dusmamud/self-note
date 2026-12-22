# Self Notes

Private, chat-style self-notes for Android. Message yourself in topics,
attach photos, videos, voice notes and files, pin important notes and set
reminders. Everything stays on the device: no account, no server, no
internet permission, and cloud backup is disabled.

## Features

- Topics with emoji/photo icon, accent colour, pin and reorder
- Left/right chat-style notes with markdown, reply, pin and reminders
- Photo, video, voice and file attachments stored in app-private storage
- Global search and per-topic search
- Home-screen widget with quick capture
- ZIP backup export/import including attachments (old JSON backups import too)
- Light/dark theme, Material You colours, 14 UI languages

## Build

Requirements: JDK 17 and the Android SDK (platform 36, build-tools 36).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Release signing is optional: set `KEYSTORE_PATH`, `STORE_PASSWORD`,
`KEY_ALIAS` and `KEY_PASSWORD` in the environment, then run
`./gradlew assembleRelease`. Without them the release APK is unsigned.

## Data and privacy

Notes live in a Room database in app-private storage. They are not
encrypted at rest; they are protected by the Android app sandbox and the
device lock. Cloud backup and device transfer are disabled in the
manifest. To move to a new phone, export a ZIP backup from the home
screen menu and import it on the new device.
