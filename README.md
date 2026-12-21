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

## Features

- **Groups** with a name, icon, currency and participants.
- **Expenses** paid by one or more people, split equally among whoever shared them.
- **Balances and settle-up**: each person's net balance, and the fewest transfers to even out.
  "Mark paid" records a settlement.
- **Share by link**: anyone with a group's invite link can join it. The owner can reset the link
  (old links stop working) and remove people.
- **Offline first**: everything is cached on the device and syncs when it's back online, with a
  marker on what hasn't reached the server yet.
- **Runs everywhere**: Android, iOS, desktop (macOS, Windows, Linux) and the browser (React app); SwiftUI on iOS.
- **Settings**: choose the default currency new groups start with; the React web app also lets you pick System/English/Español immediately. Both apps offer a System/Light/Dark theme setting.

## Tech stack

| | |
|---|---|
| Language & UI | [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html), [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/), Material 3; plus a React + MUI web app and a SwiftUI iOS app |
| Navigation | Navigation 3 |
| DI | [Koin](https://insert-koin.io/) |
| Backend | Firebase (Firestore with offline persistence, Anonymous Auth, Hosting) through the [GitLive Firebase Kotlin SDK](https://github.com/GitLiveApp/firebase-kotlin-sdk) |
| Device storage | [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings) |
| CI | GitHub Actions: signed APK published to GitHub Releases on every `v*` tag |

## Project structure

```
domain/       Pure Kotlin: entities, balance & settle-up rules, repository interfaces, use cases
data/         Firestore repositories, Firebase setup and the Koin bindings for use cases (no Compose)
shared/       Compose UI, ViewModels, Compose resources — shared by every Compose platform
bridge/       Kotlin/JS and iOS library exposing data's use cases to React and Swift as JSON DTOs and subscriptions
reactApp/     React + TypeScript + MUI web app that recreates the UI on top of bridge
androidApp/   Android launcher
iosApp/       SwiftUI app that recreates the UI on top of bridge
desktopApp/   Desktop (JVM) launcher
design/       Product spec and screen mockups
firestore.rules  Who can read and write what
```

Business rules live in `:domain` and have no UI or platform dependencies; `:data` owns the data and
DI layer, `:shared` depends on it for the Compose UI, and the platform modules only start the shared
`App()`. `reactApp` reuses the same use cases through the `:bridge` Kotlin/JS facade.

## Getting started

### Requirements

- JDK 17+ to launch Gradle (the build provisions JDK 21 for its daemon automatically)
- Android SDK, for the Android app
- Xcode, for the iOS app
- Node.js 20+ and npm, for `reactApp`
- A Firebase project

### Firebase setup

1. Create a Firebase project and register an Android, an iOS and a web app in it.
2. Enable **Firestore** and, under Authentication → Sign-in method, the **Anonymous** provider.
3. Copy `firebase.properties.template` to `firebase.properties` (it's gitignored) and fill it in
   from Project settings → General → Your apps.
4. Deploy the security rules: `firebase deploy --only firestore:rules --project <projectId>`. When they
   change, deploy them before releasing the apps.

### Run

```bash
./gradlew :androidApp:installDebug             # Android (device or emulator)
./gradlew :desktopApp:run                      # Desktop
./gradlew :desktopApp:hotRun --auto            # Desktop with Compose hot reload

cd reactApp
npm install
npm run dev                                     # React web app (Vite; syncs :bridge first)
npm run build                                   # typecheck + production build into reactApp/dist
```

iOS: open `iosApp/` in Xcode and run.

`reactApp`'s `dev`/`build` scripts run `:bridge:syncReactAppBridge` and
`:shared:syncReactStrings` first, which build the Kotlin/JS bridge into
`reactApp/src/kmp/generated/` and generate the React string catalog from the Compose
`composeResources` XML (both gitignored). It needs JDK 17+ and network access the first time Gradle
resolves the Kotlin/JS toolchain. Translations are added by placing localized `strings.xml` files
under `shared/src/commonMain/composeResources/values-<lang>/`.

### Test

```bash
./gradlew :domain:jvmTest :data:jvmTest :shared:jvmTest   # fastest
./gradlew :shared:allTests                                # every Compose target
./gradlew :bridge:jsNodeTest                         # the JSON the bridge and React exchange
cd reactApp && npm test                                   # React app (syncs the bridge first)
cd firestore-tests && npm install && npm test             # security rules, on the emulator (Java 21)
```

`.github/workflows/ci.yml` runs these (except `allTests`) and builds the web app on pushes to
`master` and on pull requests.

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
cd reactApp && npm run build
cd .. && firebase deploy --only hosting --project <projectId>
```

### Android deep links

Group links (`https://<linkHost>/join/<groupId>/<inviteToken>`) open the Android app when it is
installed and verified as an App Link. The verification file is
`reactApp/public/.well-known/assetlinks.json`, deployed with the React app to the same `linkHost`
(from `firebase.properties`). It lists two SHA-256 fingerprints, the first being the debug
certificate for local testing. Check that the other is the release signing certificate's before
shipping:

```bash
keytool -list -v -keystore release.jks -alias <alias> | grep SHA256
# it should be in sha256_cert_fingerprints in reactApp/public/.well-known/assetlinks.json
```

Then rebuild/deploy the web app and test on a device:

```bash
adb shell pm verify-app-links --re-verify io.github.gianpamx.koko
adb shell pm get-app-links io.github.gianpamx.koko
adb shell am start -W -a android.intent.action.VIEW \
  -d "https://<linkHost>/join/<groupId>/<inviteToken>"
```

## License

Koko is released under the [MIT License](LICENSE). Copyright (c) 2026 Juan Russell.

The logo uses [Manrope](https://github.com/googlefonts/manrope) Bold and
[Inter](https://github.com/rsms/inter) Medium, both licensed under the SIL Open Font License 1.1
([Manrope](licenses/Manrope-OFL.txt), [Inter](licenses/Inter-OFL.txt)).
