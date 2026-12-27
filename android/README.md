# السبحة الرقمية — Android

Native Android version of the Subha PWA (Kotlin + Jetpack Compose). It works fully offline and needs no network permission. The microphone permission is only for counting by voice, and is asked for the first time it is used.

- Application ID: `com.viryaka.subha` (the Kotlin package/namespace stays `com.subha.app`)
- minSdk 26, targetSdk 36

## Build and test

Requirements: JDK 17+ and the Android SDK (compileSdk 36). Set `sdk.dir` in `local.properties`.

```
./gradlew testDebugUnitTest  # unit tests (streaks, migration, backup, codecs, text utils)
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleTrial      # installs next to the real app (com.viryaka.subha.trial), with its own counts
./gradlew assembleRelease    # R8-minified; signed only if keystore.properties exists
```

`keystore.properties` (not committed) holds `storeFile`, `storePassword`, `keyAlias` and `keyPassword`.

## Layout

| Path | What it holds |
|---|---|
| `data/AthkarData.kt` | Library and preset groups, generated from `js/athkarData.js` |
| `data/Models.kt` | Models, settings and option lists |
| `data/Store.kt` | SharedPreferences store using the PWA's `subha_*` keys, so backups work in both versions. Writes are batched. |
| `data/Codec.kt` | Lenient JSON (de)serialization of stored values |
| `data/SubhaRepository.kt` | All persistence; each save is one disk write |
| `domain/Stats.kt` | Pure streak, history and undo rules |
| `domain/Migration.kt` | v1→v2 migration (the same rules as the PWA) |
| `domain/Backup.kt` | Backup file format shared with the PWA |
| `SubhaViewModel.kt` | Screen state and user actions |
| `feedback/Feedback.kt` | Click and completion tones synthesized off the main thread, muted when the ringer is silent or on vibrate, plus vibration |
| `voice/` | Counting by voice. `SoundEngine.kt`, `Teacher.kt` and `VoiceSession.kt` are pure and unit-tested; `Microphone.kt` reads the sound; `VoiceStore.kt` keeps the learnt patterns in a no-backup folder |
| `ui/` | Compose screens: counter, reading mode, focus mode, groups, library, stats, editor, settings |
| `res/values/strings.xml` | All UI text. Add `values-fr/` and so on to translate. |

## Features beyond the PWA
- **Per-group progress:** switching groups keeps your place for the rest of the day. Groups finished today show "أُتمّت اليوم".
- **Counting by voice:** teach a dhikr once (three times apart, five in a row), then the app counts it as you say it. It matches the shape of the sound against your own examples on the phone: no speech recognition service, no recording, nothing sent. Listening follows the group to its next dhikr if that one has been taught, and stops when you leave the app.
- **Reading mode:** long passages read 1–3 times (Ayat al-Kursi, the Quls, …) are shown in full with a "قرأتها" button.
- **Focus mode:** a full-screen dimmed view with the system bars hidden. Tap anywhere to count, swipe down to undo.
- **Settings:** dhikr text size, and an "automatic" theme that follows the system's light/dark setting.
- **Launcher shortcuts:** free mode, morning, evening and post-prayer athkar.
- **Volume keys:** an optional setting where volume up counts and volume down undoes.
- **Backups:** export and import use the system file picker. Android Auto Backup is limited to the app's store.
