<p align="center">
  <img src="logo/koko-lockup.svg" alt="Koko" height="72">
</p>

<p align="center">
  Split expenses with friends — one Kotlin codebase for Android, iOS, desktop and the web.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License"></a>
</p>

<p align="center">
  <a href="https://koko-7f5a1.web.app"><b>Try it in the browser</b></a> ·
  <a href="https://github.com/GianpaMX/koko/releases/latest">Download the Android APK</a>
</p>

---

Koko keeps track of who paid for what in a group (a trip, a flat, a dinner) and works out the
fewest payments that settle everyone up. Groups are shared by link and sync live between devices,
including offline.

<p align="center">
  <img src="design/Groups.png" alt="Group list" width="200">
  <img src="design/Group%20%C2%B7%20Expenses.png" alt="Group expenses" width="200">
  <img src="design/Group%20%C2%B7%20Balances.png" alt="Group balances" width="200">
  <img src="design/New%20expense.png" alt="New expense" width="200">
</p>
<p align="center"><sub>Design mockups from <a href="design/">design/</a>.</sub></p>

## Features

- **Groups** with a name, icon, currency and participants.
- **Expenses** paid by one or more people, split equally among whoever shared them.
- **Balances and settle-up**: each person's net balance, and the fewest transfers to even out.
  "Mark paid" records a settlement.
- **Share by link**: anyone with a group's invite link can join it. The owner can reset the link
  (old links stop working) and remove people.
- **Offline first**: everything is cached on the device and syncs when it's back online, with a
  marker on what hasn't reached the server yet.
- **Runs everywhere**: Android, iOS, desktop (macOS, Windows, Linux) and the browser (Wasm).

## Tech stack

| | |
|---|---|
| Language & UI | [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html), [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/), Material 3 |
| Navigation | Navigation 3 |
| DI | [Koin](https://insert-koin.io/) |
| Backend | Firebase (Firestore with offline persistence, Anonymous Auth, Hosting) through the [GitLive Firebase Kotlin SDK](https://github.com/GitLiveApp/firebase-kotlin-sdk) |
| Device storage | [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings) |
| CI | GitHub Actions: signed APK published to GitHub Releases on every `v*` tag |

## Project structure

```
domain/       Pure Kotlin: entities, balance & settle-up rules, repository interfaces, use cases
shared/       Compose UI, ViewModels, Firestore repositories, DI — shared by every platform
androidApp/   Android launcher
iosApp/       Xcode project hosting the shared UI
desktopApp/   Desktop (JVM) launcher
webApp/       Browser launcher (Wasm and JS)
design/       Product spec and screen mockups
firestore.rules  Who can read and write what
```

Business rules live in `:domain` and have no UI or platform dependencies; `:shared` depends on it,
and the platform modules only start the shared `App()`.

## Getting started

### Requirements

- JDK 17+ to launch Gradle (the build provisions JDK 21 for its daemon automatically)
- Android SDK, for the Android app
- Xcode, for the iOS app
- A Firebase project

### Firebase setup

1. Create a Firebase project and register an Android, an iOS and a web app in it.
2. Enable **Firestore** and, under Authentication → Sign-in method, the **Anonymous** provider.
3. Copy `firebase.properties.template` to `firebase.properties` (it's gitignored) and fill it in
   from Project settings → General → Your apps.
4. Deploy the security rules: `firebase deploy --only firestore:rules --project <projectId>`.

### Run

```bash
./gradlew :androidApp:installDebug             # Android (device or emulator)
./gradlew :desktopApp:run                      # Desktop
./gradlew :desktopApp:hotRun --auto            # Desktop with Compose hot reload
./gradlew :webApp:wasmJsBrowserDevelopmentRun  # Web (Wasm)
./gradlew :webApp:jsBrowserDevelopmentRun      # Web (JS, older browsers)
```

iOS: open `iosApp/` in Xcode and run.

### Test

```bash
./gradlew :domain:jvmTest :shared:jvmTest      # fastest
./gradlew :shared:allTests                     # every target
```

## Releases

Pushing a version tag builds, signs and publishes the Android APK to
[GitHub Releases](https://github.com/GianpaMX/koko/releases), with the commit summaries since the previous tag as notes:

```bash
git tag v1.0.0 && git push origin v1.0.0
```

The workflow (`.github/workflows/android-release.yml`) needs these repository secrets:
`FIREBASE_PROPERTIES` (the whole file), `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.

The web app is deployed to Firebase Hosting with:

```bash
./gradlew :webApp:wasmJsBrowserDistribution
firebase deploy --only hosting --project <projectId>
```

## License

Koko is released under the [MIT License](LICENSE). Copyright (c) 2026 Juan Russell.
