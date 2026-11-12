# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this
repository.

## What this is

Koko is an expense-sharing app (groups, participants, expenses, balances, settle-up) built with
Kotlin Multiplatform + Compose Multiplatform, targeting Android, iOS, Desktop (JVM) and Web (JS +
Wasm). Package: `io.github.gianpamx.koko`.

Current state: the code is still the unmodified KMP wizard template (`App.kt` with a "Click me!"
button, `Greeting`, `Platform`). The actual product is specified in `design/` and has not been
implemented yet. There are no tests and no lint/formatter configured.

## Commands

```bash
# Build / run
./gradlew :androidApp:assembleDebug            # Android APK
./gradlew :androidApp:installDebug             # install on connected device/emulator
./gradlew :desktopApp:run                      # Desktop
./gradlew :desktopApp:hotRun --auto            # Desktop with Compose hot reload (fastest UI iteration loop)
./gradlew :webApp:wasmJsBrowserDevelopmentRun  # Web (Wasm)
./gradlew :webApp:jsBrowserDevelopmentRun      # Web (JS)
# iOS: open iosApp/ in Xcode and run from there

# Tests (shared module; put tests in shared/src/commonTest, kotlin-test is already wired)
./gradlew :shared:jvmTest                      # fastest way to run commonTest
./gradlew :shared:jvmTest --tests "io.github.gianpamx.koko.SomeTest"          # single class
./gradlew :shared:jvmTest --tests "io.github.gianpamx.koko.SomeTest.someCase" # single test
./gradlew :shared:testAndroidHostTest          # Android host (JVM) unit tests
./gradlew :shared:iosSimulatorArm64Test        # Kotlin/Native
./gradlew :shared:allTests                     # every target
./gradlew :shared:connectedAndroidDeviceTest   # instrumented, needs a device
```

Gradle configuration cache and build cache are on (`gradle.properties`). The daemon JVM is pinned to
Azul 21 via `gradle/gradle-daemon-jvm.properties` and auto-provisioned by foojay; Kotlin/Java
bytecode target is 11.

## Architecture

All UI and logic live in `:shared`; the other modules are thin per-platform launchers that only call
the shared `App()` composable:

- `:shared` — KMP library. `commonMain` holds the Compose UI and logic; `androidMain`/`iosMain`/
  `jvmMain`/`jsMain`/`wasmJsMain` hold `actual` implementations of `expect` declarations (currently
  only `getPlatform()`). Builds a static `Shared` framework for iOS.
- `:androidApp` — `MainActivity` → `App()`. Plain `com.android.application` module (not KMP).
- `:desktopApp` — `main.kt` opens a `Window { App() }`. Plain Kotlin/JVM module.
- `:webApp` — `ComposeViewport { App() }`, single `webMain` source set shared by the JS and Wasm
  targets.
- `iosApp/` — Xcode project (not a Gradle module); `ContentView.swift` hosts `MainViewController()`
  from `shared/src/iosMain`.

So new features go in `shared/src/commonMain`; touch a launcher module only for platform bootstrap
concerns.

Things that differ from older Android/KMP projects:

- AGP 9 with the `com.android.kotlin.multiplatform.library` plugin: `:shared` configures Android
  inside `kotlin { android { ... } }`, not a top-level `android {}` block. Its test source sets are
  `androidHostTest` and `androidDeviceTest` (not `androidUnitTest` / `androidInstrumentedTest`).
- Compose dependencies are declared through the version catalog (`libs.compose.*` in
  `gradle/libs.versions.toml`), not the `compose.*` plugin accessors (only
  `compose.desktop.currentOs` uses the accessor).
- Compose resources go in `shared/src/commonMain/composeResources/` and are accessed through the
  generated `koko.shared.generated.resources.Res` class.
- minSdk 29, compile/target SDK 37.

## Design spec (`design/`)

`design/README.md` is the product spec and must be read before implementing any screen. Key points:

- Each `design/*.dc.html` is one phone screen mockup (390×844 dp). Treat it as a spec to rebuild
  natively in Compose with Material 3, not code to port. Layout/styling is the markup inside
  `<x-dc>`; state, sample data, derived values and handlers are in `renderVals()` in the
  `<script type="text/x-dc">` block.
- Screens: group list (`Main`), new/edit group, group detail with Expenses and Balances tabs, add
  participant, new/edit expense.
- Colors in mockups (`{{c.pri}}`, `s0`…`s4`, etc.) are Material `ColorScheme` roles; the mapping
  table is in the README. Don't port the mockup's `scheme()` function. Use dynamic color on Android
  12+ and a fallback scheme from seed `#2E7D5B` elsewhere. Participant avatar colors are user-chosen
  and fixed, not from the scheme.
- Use `MaterialTheme.typography` roles rather than raw px sizes where they match. Icons are Material
  Symbols Outlined referenced by name.
- Data model: `Group` (id, name, description, icon, currency, participants, `meParticipantId`),
  `Participant` (id, name, color; initials derived from name), `Expense` (id, name, icon, date,
  `payers: [{participantId, amount}]`, `beneficiaryIds`, split equally).
- Money is stored as integer minor units (cents), never floating point.
- Balances: net = paid − share. Settle-up is a greedy match of debtors to creditors (fewest
  payments).

Note the design README says "Jetpack Compose" and Android dynamic color, but the project is Compose
Multiplatform: build screens in `commonMain`, and put Android-only pieces such as
`dynamicLightColorScheme` behind `expect`/`actual` or in `androidMain`.
