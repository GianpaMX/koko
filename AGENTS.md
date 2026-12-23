# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this
repository.

## What this is

Koko is an expense-sharing app (groups, participants, expenses, balances, settle-up) built with
Kotlin Multiplatform, with a Compose Multiplatform UI on Android and Desktop (JVM). The web app
is a React + TypeScript + MUI app (`reactApp/`) and the iOS app a SwiftUI app (`iosApp/`); both
recreate the whole UI and reuse the KMP use cases through the `:bridge` module (Kotlin/JS for React,
the `KokoKit` framework for Swift). Package:
`io.github.gianpamx.koko`.

Current state: the theme, logo, Navigation 3, the group list screen (`groups/`; with no groups on
the device it shows Welcome instead, `WelcomeContent`, whose starting points open New group from a
`GroupTemplate` via `NewGroupRoute(template)`), the New group
screen (`newgroup/`), the Group detail screen (`groupdetail/`: header, Expenses and Balances tabs
and FAB; "Mark paid" records a `Settlement`), the Edit group screen (`editgroup/`, opened from Group detail)
the New expense screen (`newexpense/`, from Group detail's FAB), the Expense details screen
(`expensedetails/`, a receipt opened by tapping an expense row), the Balance details screen
(`balancedetails/`, a receipt of what someone's balance is made of, opened by tapping them on the
Balances tab), the Group receipt screen (`groupreceipt/`, from Group detail's top bar: every expense
and the total), the Balances receipt screen (`balancesreceipt/`, from the Balances tab's FAB: where
everyone stands and the payments, made and left; all four receipts can be shared as a PNG), the History screen
(`history/`, from the top bar's ⋮ menu, with Edit group: who did what in the group, and when) and the Edit expense screen (`editexpense/`, opened from Expense details' Edit action)
are implemented, and groups can be
shared between devices by link (`sharing/`, see Firebase below). A Settings screen in both UIs
selects the default currency for new groups. Data is stored in Firestore
(GitLive SDK) through the `Firestore*Repository` classes, with Firestore auto-ids. Each install signs
in anonymously, and `firestore.rules` lets only a group's members read and write it; a group's
link makes you one, and its owner can reset the link and remove people (see Firebase below). A device lists only the
groups it has a "me" for (see Firebase below). The rest of the
product is specified in `design/` and not built yet. Unit tests live in each KMP
module's `src/commonTest`, in `reactApp/src/test` and, for `firestore.rules`, in `firestore-tests/`; `.github/workflows/ci.yml` runs them on pushes
to `master` and on pull requests. No lint/formatter is configured.

## Commands

```bash
# Build / run
./gradlew :androidApp:assembleDebug            # Android APK
./gradlew :androidApp:installDebug             # install on connected device/emulator
./gradlew :desktopApp:run                      # Desktop
./gradlew :desktopApp:hotRun --auto            # Desktop with Compose hot reload (fastest UI iteration loop)
./gradlew :bridge:syncReactAppBridge      # build the Kotlin/JS bridge and copy it into reactApp
./gradlew :shared:syncReactStrings             # generate the React string catalog from composeResources
./gradlew :shared:verifyLocalizedStrings       # check every values-* strings.xml against the default
cd reactApp && npm install && npm run dev      # React web app (Vite; syncs the bridge first)
cd reactApp && npm run build                   # typecheck + production build (reactApp/dist)
cd reactApp && npm test                        # Vitest (syncs the bridge first)
# iOS: open iosApp/ in Xcode and run from there (its build phase runs the two tasks below)
./gradlew :bridge:embedAndSignAppleFrameworkForXcode  # the KokoKit framework (Xcode calls it)
./gradlew :shared:syncIosStrings               # generate iosApp/iosApp/Generated/Strings.swift

# Tests (put them in <module>/src/commonTest; kotlin-test is wired in each KMP module)
./gradlew :domain:jvmTest                      # domain rules, entities and use cases
./gradlew :data:jvmTest                        # Firestore mappers/writes and device settings
./gradlew :bridge:jsNodeTest              # the JSON the bridge and React exchange
./gradlew :bridge:iosSimulatorArm64Test        # the same, on Kotlin/Native
cd firestore-tests && npm install && npm test  # firestore.rules, on the Firestore emulator (Java 25)
./gradlew :shared:jvmTest                      # fastest way to run commonTest
./gradlew :shared:jvmTest --tests "io.github.gianpamx.koko.SomeTest"          # single class
./gradlew :shared:jvmTest --tests "io.github.gianpamx.koko.SomeTest.someCase" # single test
./gradlew :shared:testAndroidHostTest          # Android host (JVM) unit tests
./gradlew :shared:allTests                     # every target
./gradlew :shared:connectedAndroidDeviceTest   # instrumented, needs a device
```

Web: every push to master runs `.github/workflows/ci.yml`; once its `test` and `firestore-rules`
jobs pass, `deploy-web` builds the React app with the real Firebase options and deploys it to
Firebase Hosting (live channel, project from `firebase.properties`). Hosting only: deploy
`firestore.rules` by hand. Repository secrets: `FIREBASE_PROPERTIES` and `FIREBASE_SERVICE_ACCOUNT`
(the JSON key of a service account with Firebase Hosting Admin and API Keys Viewer).

Dependencies: `.github/dependabot.yml` has Dependabot open weekly, grouped version-update PRs for
Gradle (the version catalog and the wrapper), both npm apps (`reactApp/`, `firestore-tests/`) and the
GitHub Actions; CI checks each. It leaves out the Swift packages, which follow the GitLive versions
(rerun `:bridge:integrateLinkagePackage` after a GitLive bump), and `kotlin-js-store/yarn.lock`
(`./gradlew kotlinUpgradeYarnLock` after a Kotlin or GitLive bump, which its PRs don't run), and
ignores `firebase-bom`, pinned to GitLive's.

Website: `website/` is Koko's landing page, for people who might use the app (the URL for the
store listings), not for developers: what Koko does as a walk-through, its features, that it's open
source, and where to get it. Its privacy policy is in `website/privacy/` (see below). Static HTML/CSS, no build: `index.html` (English) and `es/index.html`
(Spanish) say the same thing, so change both together. `.github/workflows/pages.yml` publishes it to
GitHub Pages (`https://gianpamx.github.io/koko/`) on pushes to master that touch it, so every
path in it is relative. Its pictures in `website/img/` (and `img/es/`) are the real Compose screens
with the preview sample data, rendered by `WebsiteScreenshots` (`shared/src/jvmTest`); regenerate them
after changing those screens with
`KOKO_SCREENSHOTS_DIR=website/img ./gradlew :shared:jvmTest --tests "*WebsiteScreenshots*"`
(without the variable the test does nothing). Composing in `:shared`'s jvmTest needs firebase-java-sdk
without its bundled `androidx.savedstate`, like the desktop app: both apply
`gradle/strip-bundled-savedstate.gradle.kts`. The App Store button is "Coming soon" until its URL is
filled in (`APP_STORE_URL` comment in both pages).

Store assets: `store/play/` holds the Play Store listing's graphics, in English and in Spanish
(`es/`), drawn from the real screens by `PlayStoreScreenshots` (`shared/src/jvmTest`) with
`KOKO_PLAY_DIR=store/play ./gradlew :shared:jvmTest --tests "*PlayStoreScreenshots*"`: the phone
screenshots in `phone/` (and `phone/es/`), one 1080×1920 PNG per step of the website's "How it works"
(its title, the first paragraph of its text and the screen in a phone), the 10-inch tablet ones in
`tablet/` (2560×1440: a caption above the app on a tablet, list-detail and the dialogs over it), and
`feature-graphic.png`
(1024×500, no alpha: the logo, Welcome's title and text, and the group list).
Its text mirrors the website's steps, and both use the screens in `website/Shots.kt`: change them together.
`store/play/icon.png` is the listing's 512×512 icon, drawn from the launcher icon by
`python3 store/play/icon.py store/play/icon.png`: redraw it if that icon changes.

Privacy policy: `website/privacy/index.html` (English) and `website/privacy/es/index.html`
(Spanish), pages of the website, so they're live at `https://gianpamx.github.io/koko/privacy/` (the
URL for the store listings) once the Pages workflow runs. Settings links to them in both UIs
(`privacy_policy_url` in `strings.xml`). Keep the two languages saying the same thing, and update
them, and their date, when the app starts storing or sending anything new.

Releases: pushing a `v*` tag (`git tag v1.0.0 && git push origin v1.0.0`) runs
`.github/workflows/android-release.yml`, which builds `:androidApp:assembleRelease` and
`:androidApp:bundleRelease` (unsigned; `KOKO_VERSION_NAME`/`KOKO_VERSION_CODE` set the version, from
the tag and the run number, which only goes up, as Play needs), signs the APK with `zipalign` +
`apksigner` and the App Bundle (which `apksigner` can't sign) with `jarsigner`, with the same key, and
publishes `koko-<version>.apk`, `koko-<version>.aab` (the one to upload to Google Play) and
`koko-<version>-mapping.txt` to a GitHub Release whose notes are the first line of each commit since the previous `v*` tag.
Then it uploads the bundle to Google Play's closed testing track (`alpha`, rolled out at once;
`r0adkll/upload-google-play`) with those notes, cut to whole lines within Play's 500 characters, as
"What's new" (`en-US`) and the mapping. Version codes are the workflow's run number, so they only
go up, but they must stay above any bundle uploaded to Play by hand. Gradle
never sees the keystore. Release builds are shrunk and obfuscated by R8 (`isMinifyEnabled`,
`isShrinkResources`; rules in `androidApp/proguard-rules.pro`, where the libraries' own consumer
rules suffice so far): its mapping travels in the bundle, so Play deobfuscates crashes, and the
release's `-mapping.txt` reads the APK's (`retrace`). R8 only breaks things at run time, so try a
release build on a device after adding a library or anything reflective. With Play App Signing that key is only Play's upload key: Play signs what it
installs with its own, so `assetlinks.json` also needs Play's app-signing certificate's SHA-256
(Play Console → App integrity) for App Links to verify on Play installs. Repository
secrets: `FIREBASE_PROPERTIES` (the whole file), `ANDROID_KEYSTORE_BASE64`
(`base64 -i release.jks | pbcopy`), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`, `PLAY_SERVICE_ACCOUNT_JSON` (the JSON key of a Google Cloud service account,
with the Google Play Android Developer API on, invited in Play Console → Users and permissions with
"Release apps to testing tracks" for Koko).

Gradle configuration cache and build cache are on (`gradle.properties`). The daemon JVM is pinned to
Azul 21 via `gradle/gradle-daemon-jvm.properties` and auto-provisioned by foojay; Kotlin/Java
bytecode target is 17.

## Architecture

Business rules live in `:domain`, non-UI data and DI in `:data`, Compose UI in `:shared`, and the
React UI in `reactApp/` and the SwiftUI one in `iosApp/` (both via `:bridge`); the platform modules are thin
per-platform launchers that only call the shared `App()` composable:

- `:domain` — pure Kotlin KMP library (package `io.github.gianpamx.koko.domain`): `entity/` entities
  (`Group`, `GroupIcon`, `Participant`, `AvatarColor`, `Money`, `Expense`, `ExpenseIcon`, `Payer`,
  `Settlement`, `SyncStatus`, and `Balance`/`Transfer` with the balance and settle-up rules),
  `repository/` interfaces and `usecase/` classes. Its only dependencies are
  `kotlinx-coroutines-core` and `kotlinx-datetime` (exposed as `api`, for `LocalDate`). It must stay free of
  Compose, Android, iOS, web and DI-framework types: no `Color`, no `DrawableResource`, no
  `expect`/`actual`. It has no Android target on purpose; `:shared`'s Android target consumes its
  `jvm` target.
- `:data` — KMP library (package `io.github.gianpamx.koko`): `data/` (Firestore repositories and
  documents, auth, settings, ID generators), `firebase/` (`initializeFirebase()` and generated
  options), `sharing/GroupLinks`, `AppDispatchers`, `Today`, `ToLocal`, and `di/DataModule.kt` (repositories and infrastructure) and
  `di/DomainModule.kt` (all use cases). No Compose or UI types, so both `:shared` and `:bridge` can depend on it. Has a
  `jvm` target (also consumed by Android), `android`, `js` (for `:bridge`) and iOS targets.
- `:shared` — KMP library. Depends on `:data` (`api`) and `:domain`. `commonMain` holds the Compose UI
  and ViewModels; platform source sets hold Compose-specific actuals (`dynamicColorScheme()`,
  `SystemBarsAppearance()`, `rememberShareText()`, `rememberShareImage()`). It has no iOS targets:
  iOS is the SwiftUI app.
- `:bridge` — KMP library (JS and iOS targets) depending on `:data`. `commonMain/.../bridge/KokoBridge.kt`
  (an `object`) exposes every use case as suspend functions returning JSON and Flow-backed
  `Subscription`s (`onData`/`onError` callbacks); `src/jsMain/.../bridge/ReactBridge.kt` is its
  `@JsExport` face for React (Promises, `Double` for `Long`), and the iOS targets build it as the
  static `KokoKit` framework, where Swift calls `KokoBridge.shared` (suspend functions are `async
  throws`; anything that can fail is `@Throws`, or an exception would crash the app; the DTOs are
  internal, so only JSON crosses), with `@Serializable` JSON DTOs in `src/commonMain/.../bridge/BridgeDtos.kt`.
  `:bridge:syncReactAppBridge` copies the production ES-module distribution into
  `reactApp/src/kmp/generated/` (gitignored); the React typed wrapper is `reactApp/src/kmp/bridge.ts`.
  It also exports the pure rules the forms need (`splitEqually`, `initialsOf` and the amount
  functions of `:domain`'s `AmountText.kt`): never rewrite a domain rule in TypeScript. A subscription
  whose Flow fails calls `onError` and is over.
- `reactApp/` — Vite + React + TypeScript + MUI web app (`npm run dev`/`build`). It owns its own
  theme (`src/theme.ts`, mapped to Koko's Material 3 colors), currency catalog (`src/currencies.ts`),
  components and screens under `src/screens/` (`WelcomeContent`, `GroupsScreen`,
  `GroupDetailScreen`, `ExpenseDetailsScreen`, `BalanceDetailsScreen`, `GroupReceiptScreen`, `BalancesReceiptScreen`, `HistoryScreen`, `GroupForms`, `ExpenseForms`, `JoinGroupScreen`).
  Routes mirror the Compose navigation and `/join/:groupId/:inviteToken`; forms and receipts
  open as dialogs on `wide` windows, and editing from details nests `/edit` under the details route
  so closing it returns to the live-updated receipt. The expense routes are also nested under
  `balances/:participantId`, `history` and `receipt`, so an expense opened from any of them returns to it. The receipts are
  built from `src/receipt.tsx`, which exports them as a light-palette PNG through `html-to-image`, using Web Share, then clipboard copy, then download.
  It talks only to `src/kmp/bridge.ts`, never to domain types directly.
  `App.tsx`'s `GroupsLayout` route keeps one `GroupsScreen` (and the open group) mounted while forms,
  Expense details and Settings open over it as child routes in an `Overlay`; a click outside closes
  only the ones with nothing to lose (`closeOnClickOutside`). Settings and New group remember the
  group behind them in the router's state (`RouteState`). Screens read live queries with `useLive`,
  and show `LoadingState` (a spinner, or an error with a retry) until they answer. Anything clickable
  is an MUI button or a `ButtonBase`, so it works from the keyboard.
- `:androidApp` — `MainActivity` → `App()`. Plain `com.android.application` module (not KMP).
- `:desktopApp` — `main.kt` opens a `Window { App() }`. Plain Kotlin/JVM module. The first window
  gives the app 1116×768 dp (`InitialContentSize`: size with the `Wide` layout),
  then it reopens at its last floating size, which `WindowSizeStore` keeps in java.util.prefs
  (node `io/github/gianpamx/koko/window`; remove it to start over).
- `iosApp/` — Xcode project (not a Gradle module): the SwiftUI app, iOS 18.2+. Its folders are
  synchronized, so a new `.swift` file joins the target by itself. `KokoApp.swift` initializes the
  bridge, waits for sign-in and handles `onOpenURL`. `Bridge/` is the counterpart of `bridge.ts`:
  `Bridge.swift` (typed `async` wrappers), `Models.swift` (`Codable` mirrors of `types.ts`) and
  `Live.swift` (`Live<T>` and `.live(_:id:_:)`, the counterpart of `useLive`). It follows Apple's
  Human Interface Guidelines rather than porting Material: system colors, Dynamic Type text styles
  and standard controls (`List`/`Form`, `NavigationSplitView`, toolbars, segmented pickers,
  alerts and confirmation dialogs), with Koko's colors only as the tint (`AccentColor`), icon tiles
  and avatars; a new screen uses those, not a copy of the Compose layout. `Design/` holds the
  theme (`K`, copied from `theme.ts`, used by the receipts, whose shared image needs the light palette, tiles and avatars), `L10n` (strings from the generated `Generated/Strings.swift`,
  committed so a fresh clone builds: rerun `:shared:syncIosStrings` after changing `strings.xml`),
  currencies and money format, components and the receipt (`Receipt.swift`). `Navigation/` is the
  `Router` (open group, routes pushed over it, a `Sheet` for forms, Settings and Join) and `RootView`
  (a `NavigationSplitView`: a stack on narrow windows, list-detail on wide ones). `Screens/` mirrors
  `reactApp/src/screens`. Icons are SF Symbols, the closest one to each Material icon, named in
  `GroupIcon.symbol`/`ExpenseIcon.symbol` (`Design/Components.swift`) and at each call site: a new
  Compose icon needs its SF Symbol picked there; fonts are in `iosApp/iosApp/Fonts/`. Like React, it never rewrites a
  domain rule: it calls the bridge's.
- `reactApp/` is the only web app; its production build in `reactApp/dist` is what Firebase Hosting
  serves (see `firebase.json`).
  The build is split by how often code changes (`codeSplitting` in `reactApp/vite.config.ts`: screens in
  `index`, then `koko`, `kotlin`, `firebase`, `mui`, `react`), and `/assets` is cached for good, since
  its names have a hash, so a release only makes browsers fetch what's new. Screens aren't loaded on
  demand: they're a small part, and everything else is needed at start-up.

So rules and entities go in `domain/src/commonMain`, data/Firebase/use-case wiring in
`data/src/commonMain`, Compose screens in `shared/src/commonMain`, React screens in
`reactApp/src/screens` and SwiftUI screens in `iosApp/iosApp/Screens`; touch a launcher module only for platform bootstrap concerns. `:shared`
depends on `:data` and `:domain`; `:bridge` depends on `:data` and `:domain`; nothing in
`:domain`/`:data` depends on `:shared` or the React and iOS apps. A screen or behaviour lives in
three UIs (Compose, React, SwiftUI): change them together.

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

### Firebase

Koko uses the GitLive Firebase Kotlin SDK (`dev.gitlive:firebase-*`, 3.0 beta) from `commonMain`.

- Project settings live in the gitignored `firebase.properties` at the root; copy
  `firebase.properties.template` and fill it in from the Firebase console. Base keys come from the
  Android app; `ios.applicationId`/`ios.apiKey` and `web.*` override them, because Firebase
  registers one app per platform and the iOS SDK aborts on a non-`:ios:` app id. The
  `:data:generateFirebaseOptions` task turns it into `data/.../firebase/FirebaseConfig.kt` (generated,
  `internal fun firebaseOptions(FirebaseTarget)`; each platform's `actual val firebaseTarget` picks
  its options); without the file they're null and the app fails at start-up saying so.
- Each launcher calls `initializeFirebase()` (`data/.../firebase/KokoFirebase.kt`) before `App()`:
  Android's `KokoApplication` (so Crashlytics starts with the process), desktop `main.kt`, and the bridge's `initialize()` for web
  and iOS. Options are passed in code, so there's no `google-services.json` or
  `GoogleService-Info.plist`. On desktop it runs on firebase-java-sdk (`FirebasePlatform`, whose
  key-value store, which holds the signed-in account, is `~/.koko/firebase/platform.properties`;
  Firestore's cache goes in `~/.koko/firebase` too); it's a fat jar bundling an old `androidx.savedstate`, which
  an artifact transform (`gradle/strip-bundled-savedstate.gradle.kts`, applied by `desktopApp` and
  `:shared`) strips so Compose's own isn't shadowed (on every `*RuntimeClasspath` of `desktopApp`,
  since `hotRun` resolves its own `composeHotReloadDevRuntimeClasspath`, and on `:shared`'s
  `jvmTestRuntimeClasspath`). On iOS the Firebase iOS SDK comes through Swift Package Manager: the
  Kotlin Gradle plugin generates `iosApp/KotlinMultiplatformLinkedPackage/` from the KMP
  dependencies' Swift package requirements and the Xcode project links it (versions pinned in
  `project.xcworkspace/xcshareddata/swiftpm/Package.resolved`). After adding or upgrading a KMP
  dependency with Swift packages, rerun
  `XCODEPROJ_PATH="$PWD/iosApp/iosApp.xcodeproj" ./gradlew :bridge:integrateLinkagePackage`.
- Crash reports (Android and iOS): Firebase Crashlytics (`firebase-crashlytics`, on the BOM GitLive
  brings in) is opt-in. The manifest turns collection off (`firebase_crashlytics_collection_enabled`),
  and `App()` applies the `koko.crashReports` setting (default off; Settings' "Send crash reports",
  shown only where `CrashReporter.available`) through `CrashReporter` (`shared/.../crashreports/`;
  the Android actual never turns it on in a debuggable build and deletes unsent reports while it's
  off). Desktop and React send none and have no switch: the one setting that isn't in every UI.
  The Crashlytics Gradle plugin needs the Google Services plugin for the app id it uploads R8's
  mapping under, so `androidApp/build.gradle.kts`'s `generateGoogleServicesJson` writes a
  `google-services.json` from `firebase.properties` into `build/` (`gradle/google-services-json.gradle.kts`;
  none is committed; without the file the plugin only warns), handed to the plugin's tasks from an
  `onVariants` that runs after its own. Its resources would let Firebase's `FirebaseInitProvider` start
  Firebase before `KokoApplication`, which then fails, so the manifest removes that provider. Release builds upload the mapping (`uploadCrashlyticsMappingFileRelease`);
  add `-x uploadCrashlyticsMappingFileRelease` to build one locally without uploading.
  iOS links the `FirebaseCrashlytics` product of the same `firebase-ios-sdk` package the GitLive
  subpackages bring (a remote package reference in the Xcode project, so one FirebaseCore), and
  Info.plist's `FirebaseCrashlyticsCollectionEnabled` starts it off. `CrashReporter.swift` (`Design/`)
  applies the setting (read and written through the bridge's `getCrashReportsEnabled`/
  `setCrashReportsEnabled`) once `Bridge.initialize()` is done, never on in Debug builds, deleting
  unsent reports while it's off; Settings shows the switch. Kotlin exceptions nobody catches would
  only show as an abort, so the bridge's `UnhandledKotlinExceptions` (`iosMain`) hands each to Swift,
  which records it with its Kotlin stack (`record(exceptionModel:)`) before the app ends. The
  "Upload dSYMs to Crashlytics" build phase runs only for archives, with the app id from
  `firebase.properties`' `ios.applicationId` (there's no `GoogleService-Info.plist`).
- Auth: Firebase Anonymous Auth (enable the Anonymous provider in the console), through
  `AuthRepository` (`FirebaseAuthRepository`). `App()` wraps everything in `SignInGate`
  (`signin/`), which waits for `SignIn` the first time an install runs (that needs the network;
  the SDK keeps the account after that) and offers a retry. Repositories can assume a uid.
- Members: only a group's members read or write it. A member is `groups/{groupId}/members/{uid}`
  (`MemberDocument`: the `invite` it joined with and the `participantId` it said it is, kept up to
  date by `setMyParticipant` from SetMeParticipant, AddMeParticipant and UpdateGroup).
  `GroupDocument` has `ownerUid` (the creator; `Group.isOwner`) and `inviteToken`
  (`Group.inviteToken`, a Firestore auto-id). `createGroup` writes the owner's membership in the
  same batch. `joinGroup` (the `JoinGroup` use case) is the one write that waits for the server
  (with a timeout): it returns `JoinResult.Joined`, `InvalidInvite` (wrong or reset token, no such
  group) or `Offline`. The owner sees "People with access" in Edit group (`GetGroupMembers`,
  `RemoveMember`, `ResetInviteLink`, which replaces the token). A group this device can't read any
  more (removed, left) reads as missing: listeners go through `whileDenied` (`FirestoreQueries.kt`),
  which retries a few refusals quietly first, since a listener can reach the server before the
  batch that creates a group does.
- Forgetting groups: once the server says a group is gone for this device (its document doesn't exist,
  or it refuses it and this device's own membership doesn't exist), `FirestoreGroupRepository` deletes
  its "me", so the cache doesn't show it again on the next launch. A refusal alone never does: the
  rules let anyone `get` their own membership, missing or not, to tell the two apart.
- A group's "me" (`Group.meParticipantId`) is per device: it isn't in `GroupDocument`.
  `MeParticipantRepository` keeps it in device storage (`SettingsMeParticipantRepository`, on
  multiplatform-settings' no-arg `Settings`: SharedPreferences, NSUserDefaults, java.util.prefs,
  localStorage; keys `koko.me.<groupId>`). CreateGroup and UpdateGroup save it, and the group
  repository puts it on the groups it serves (`GroupDocument.toGroup` / `groupsFrom` take it as a
  parameter). It also scopes the device: `observeGroups()` and `observeExpenses()` only cover the
  groups with a stored "me". DeleteGroup forgets the "me", which takes the group off this
  device's list, and leaves the group (`leaveGroup`, so it takes a new link to come back); its
  documents, expenses and settlements stay in Firestore for everyone else in it.
  `getGroup(id)` and `observeGroup(id)` (behind Group detail's summary and balances) serve any
  group this device is a member of, with a null "me" until it says who it is (a group joined by
  link isn't listed until then)
  (Friday padel's preview sample has none): Group detail then asks "Who
  are you?" in a dialog, `SetMeParticipant` stores the answer, and a new expense's default payer
  falls back to the first participant.
- Sharing a group: Group detail's share button sends `https://<linkHost>/join/<groupId>/<inviteToken>`
  (`GroupLinks`; `linkHost` in `firebase.properties`, default `<projectId>.web.app`, generated as
  `linkHostOrNull` and also read by `androidApp/build.gradle.kts` for the manifest's App Links
  filter). The invite token is the secret; a link without one (from before invites) doesn't join.
  Opening the link calls `openLink(url)` (Android
  `MainActivity`, singleTask; iOS `KokoApp`'s `onOpenURL`, which opens `JoinGroupScreen`; web `openLaunchLink()` in `main.kt`),
  and `KokoNavDisplay` pushes `JoinGroupRoute(groupId, inviteToken)` (`joingroup/`), which joins
  and replaces itself with `GroupDetailRoute`, whose "Who are you?" stores the "me" or, with
  "Not on the list", adds a participant (`AddMeParticipant`, `GroupRepository.addParticipant`, an
  `arrayUnion` on `participantIds`). Desktop, or any device a link doesn't open the app on, pastes
  it into the group list's "Join a group" dialog, which joins the same way. `firebase.json` hosts the web app on Firebase
  Hosting with every path that isn't a file rewritten to `index.html` (which has `<base href="/">`),
  so links and reloads work without the app. App Links/Universal Links only open the app once verified: that needs
  `.well-known/assetlinks.json` (signing cert SHA-256) and `apple-app-site-association` (team id)
  on the host, plus the Associated Domains capability (`applinks:<linkHost>`) in Xcode. Android's
  file lives at `reactApp/public/.well-known/assetlinks.json` (Vite copies it into `reactApp/dist`
  and `firebase.json` no longer ignores dotfiles). It lists two certificates, the first
  being the development debug one; release APKs only verify if the other is the release signing
  certificate's SHA-256 (`keytool -list -v -keystore release.jks -alias <alias>` or `apksigner verify
  --print-certs`). Test with `adb shell pm verify-app-links --re-verify io.github.gianpamx.koko` and
  `adb shell pm get-app-links io.github.gianpamx.koko`.
- History: `groups/{groupId}/activity/{autoId}` (`ActivityDocument`) says who did what and when. Every
  write method of the group, expense and settlement repositories takes the `ActivityEvent` it goes
  down as (built by its use case with the functions in `:domain`'s `Activity.kt`; null when nothing
  changed), and `FirestoreActivityLog` adds it to the same batch: both are stored or neither is. So
  **deploy `firestore.rules` before any app that writes something new there** (a type of entry is
  fine, a field isn't): rules that reject the entry reject the change itself. Entries are signed with
  the account's `uid`, the `participantId` its own membership has (from the cache; left out if it isn't
  there within a second) and the server's `recordedAt`, which the rules check, and nobody can edit or
  delete one. `at` is the device's clock. People and expenses are kept by the name they had.
  `ActivityType` and `ActivityChangeKind` are stored by name; unknown ones read as `Unknown`.
  `GetGroupHistory` / `GetExpenseHistory` work out who did each (joining comes before saying who you
  are, so it's whoever that account said it was next). The texts are put together in `HistoryMapper`
  (Compose), `reactApp/src/history.tsx` and `iosApp/iosApp/Screens/HistoryScreen.swift`: change them together. Apps from before this write no entries.
- Data layout and rules: `groups/{groupId}` is the only top-level collection; participants,
  expenses, settlements, members and activity are its subcollections (`groupCollection(groupId, name)` in
  `FirestoreDocuments.kt`; expense and settlement documents still repeat `groupId`). `firestore.rules`
  (deployed with `firebase deploy --only firestore:rules`, wired in `firebase.json`) needs a
  signed-in member for everything: `get` but never `list` on groups, reads and writes inside a
  group's subcollections (writes only under an existing group, with a matching `groupId`). Creating
  a group needs `ownerUid` = you and your membership in the same batch; joining needs the group's
  current `inviteToken`; members may only change their own `participantId`; nobody changes
  `ownerUid`, and only the owner changes `inviteToken` or removes others (anyone may leave).
  `updateGroup` merges only the fields the form edits, so a stale cache can't revert the token.
  There are no collection-group queries and no top-level `in` queries. So repositories read a group by id and keep one listener per group, merged
  with `combineAll` (`FirestoreQueries.kt`); expenses and settlements are addressed with their
  `groupId` (`GetExpenseDetails(groupId, expenseId)`, `ExpenseDetailsRoute(groupId, expenseId)`,
  `EditExpenseRoute(groupId, expenseId)`).
- Data works offline. `initializeFirebase()` turns on Firestore's persistent cache (the default on
  Android/iOS, IndexedDB on web, SQLite in `~/.koko/firebase` on desktop). Repositories send every
  write through `FirestoreWrites`, which returns once the write is in the local cache and leaves
  the wait for the server in the background (rejections are only logged; Firestore rolls them
  back). One-off reads use `snapshots.first()`, which answers from the cache when it can.
- Sync status: repositories listen with `includeMetadataChanges` (`snapshotsWithSyncStatus`, and
  `snapshots(includeMetadataChanges = true)` on group documents) and map each document's `hasPendingWrites` to the entity's
  `SyncStatus` (`Pending` until the server confirms it). A `Group`'s own status covers its document
  and participants; `GroupSummary.syncStatus` rolls up its expenses and settlements too. The group
  list, Group detail's top bar and expense rows show `SyncPendingIcon` while pending.
- Adding the SDK's JS npm packages changes `kotlin-js-store/`; run `./gradlew kotlinUpgradeYarnLock`
  after a GitLive upgrade and commit the lockfile.

## Conventions

Packages under `shared/src/commonMain/kotlin/io/github/gianpamx/koko/`:

| Package                   | Holds                                                                    |
|---------------------------|--------------------------------------------------------------------------|
| `designsystem/`           | `KokoTheme`, color schemes, typography, logo                             |
| `designsystem/component/` | Reusable composables shared by more than one screen                      |
| `mapper/`                 | Domain entity → UI type conversions                                      |
| `di/`                     | Koin modules: `dataModule` + `domainModule` in `:data` (repositories/use cases), `appModule` in `:shared` (includes `dataModule` + `domainModule` + `CurrencyRepository` + ViewModels) |
| `data/` (in `:data`)      | `:domain` repository implementations (`FirestoreGroupRepository`,      |
|                           | `FirestoreExpenseRepository`, `FirestoreSettlementRepository`),          |
|                           | `FirestoreIdGenerator` (Firestore auto-ids for one collection),           |
|                           | `SettingsMeParticipantRepository` (each group's "me", on the device),     |
|                           | `FirebaseAuthRepository` (this install's anonymous account)              |
| `data/` (in `:shared`)    | `SampleData.kt` (preview fixtures only; Firestore starts empty),         |
|                           | `CurrencyRepository` (hardcoded currencies with name `StringResource`s) |
| `data/firestore/` (in `:data`) | Firestore collections, `@Serializable` documents, their mappers and  |
|                           | `FirestoreQueries` (`combineAll`: one listener per group, merged;        |
|                           | `whileDenied`: a group you can't read reads as missing)                  |
|                           | and `FirestoreWrites` (writes that don't wait for the server)            |
| `firebase/` (in `:data`)  | `initializeFirebase()` and the generated `firebaseOptions`               |
| `navigation/`             | `KokoNavDisplay`: `@Serializable` `NavKey` routes and the back stack     |
| `sharing/`                | `GroupLinks` (build/parse join links), `IncomingLinks`/`openLink`,       |
|                           | `rememberShareText()` and `rememberShareImage()` (`expect`: share sheet  |
|                           | on Android; clipboard on desktop)                                        |
| `signin/`                 | `SignInGate`: waits for this install's account before the app starts     |
| `groupform/`              | Form model (`GroupForm`) and composables shared by New/Edit group        |
| `expenseform/`            | Form model (`ExpenseForm`), amount fields and composables for expenses   |
| `<feature>/` (`groups/`)  | One `XScreen.kt` + `XViewModel.kt` pair per screen                       |

- **Theme.** Wrap Compose UI in `KokoTheme`. It uses `dynamicLightColorScheme` /
  `dynamicDarkColorScheme` on Android 12+ and falls back to `KokoLightColorScheme` /
  `KokoDarkColorScheme` everywhere else (older Android, iOS, Desktop). Read colors from
  `MaterialTheme.colorScheme` roles; never hardcode them. The only fixed colors are participant
  avatars (`AvatarColor`). The React app mirrors both schemes in `reactApp/src/theme.ts`
  and uses the same fixed avatar colors in `reactApp/src/currencies.ts`.
- **Receipts.** Expense details, Balance details, Group receipt and Balances receipt are printed on the same paper (torn zigzag
  edges, monospaced text, dashed lines, double line above the total, Koko logo at the foot) from
  `designsystem/component/Receipt.kt` (`ReceiptScaffold` and the `Receipt…` composables) and
  `reactApp/src/receipt.tsx` and `iosApp/iosApp/Design/Receipt.swift`: change them together. "Ticket" only means the expense category.
  The receipt is drawn twice, the second time for the shared image, where nothing may be clickable.
  Images are 3× size, less when that would be taller than 16,000 px (about 90 expenses), which devices can't draw.
- **Receipt image sharing.** The image is the receipt on a light palette
  (`KokoLightColorScheme` in Compose, explicit light CSS variables in React), independent of the
  active app theme. Compose records a hidden light copy with `GraphicsLayer`
  (`ReceiptRecorder`, at a fixed width, density and font scale so every device shares the same image,
  except for amounts, which follow the sender's number format)
  and shares the PNG via the `rememberShareImage()` actuals: Android `FileProvider`
  (`androidApp/src/main/res/xml/share_paths.xml`) + `ACTION_SEND`, desktop clipboard. SwiftUI draws
  it with `ImageRenderer` in the light scheme and shares it with `UIActivityViewController`. React uses `html-to-image` and
  `reactApp/src/shareImage.ts` (Web Share, with clipboard/download fallbacks). `html-to-image` copies
  the exported element's own position and drops CSS variables inside an `<svg>`: export an
  unpositioned child of the off-screen wrapper, and set SVG colors on the `<svg>` itself.
- **Domain → UI mapping.** Domain entities carry no UI types: `AvatarColor` holds ARGB `Long`s,
  `GroupIcon` is a plain enum, `Money` is minor units + currency code. `mapper/` converts them with
  extension functions (`AvatarColor.containerColor: Color`, `GroupIcon.drawable: DrawableResource`,
  `Money.toMoneyAmount(symbol)`, `Participant.toAvatar()`). A ViewModel's `State` holds only mapped UI
  values, so composables never import `domain`. Text that needs a string resource is formatted in
  the composable, not the ViewModel: money is a `MoneyAmount` (minor units, code, symbol
  `StringResource` from `CurrencyRepository`) shown with `MoneyAmount.format()`.
  `formatMoney` (`expect`/`actual`; `reactApp/src/currencies.ts` in React, with `Intl`) writes it as the
  region chosen in Settings does, or the device's ("$1,400.50", "1.400,50 $"), with Koko's symbol and
  always two decimals. Compose reads the region from `LocalNumberLocale`, provided by `App()`; React
  components call `useFormatMoney()`. Amount fields keep exactly what's typed: `parseMinorUnits`
  (`:domain`'s `AmountText.kt`) reads `,` or `.` as the decimal mark, uses the number format's mark
  (`DecimalMark`, `useDecimalMark()`) only to decide whether "1,250" means thousands, and returns null
  rather than guess, which shows an error and blocks saving.
- **One state holder per screen.** `XViewModel : ViewModel()` declares a nested `data class State`,
  keeps a private `MutableStateFlow(State())` and exposes it as `val state: StateFlow<State>`. Events
  are plain functions on the ViewModel. It takes its use cases as constructor parameters.
- **DI (Koin).** Bindings live in `data/.../di/DataModule.kt` (`single` for repositories, Firebase
  setup, `AppDispatchers`, settings, clocks and ID generators) and `data/.../di/DomainModule.kt`
  (`factoryOf(::X)` for use cases); `shared/.../di/AppModule.kt` includes `dataModule` and
  `domainModule` and adds `CurrencyRepository` and ViewModels. `:bridge` starts Koin with
  `dataModule` and `domainModule` only.
  Id generators are one `FirestoreIdGenerator` per collection, bound `named(collection)`; use cases
  that take one are bound with an explicit `factory { … get(named(…)) }` (`CreateGroup` takes the
  groups and the participants generators, since participants are stored in their own collection).
  `App()` starts Koin with `KoinApplication(configuration = koinConfiguration { … })`, so the
  launchers need nothing. Screens get their ViewModel with `koinViewModel<XViewModel>()`. `:domain`
  never sees Koin; its classes are bound from `:shared`. `di/AppModuleTest.kt` (`jvmTest`) runs
  `appModule.verify()` to catch missing bindings, and resolves the `factory { … }` use cases that
  `verify()` can't see into.
- **Dispatchers.** A ViewModel never uses `Dispatchers` directly. It takes `AppDispatchers`
  (`main`/`io`/`default`) in its constructor and launches with
  `viewModelScope.launch(dispatchers.io)`. Production passes `DefaultAppDispatchers`; tests pass
  `TestAppDispatchers(StandardTestDispatcher())` and drive it with `advanceUntilIdle()`
  (`groups/GroupsViewModelTest.kt` is the reference). Likewise today's date comes from an injected
  `Today`, never from the system clock directly, and local times from `ToLocal`, so tests can pin them.
- **Navigation 3.** Routes are `@Serializable` objects/classes implementing `NavKey` in
  `navigation/KokoNavDisplay.kt`. Register every new route in its `SavedStateConfiguration`
  polymorphic module (non-JVM targets need it to save the back stack) and add an `entry<Route>`.
  The ViewModel-store entry decorator scopes each screen's `koinViewModel()` to its entry. Screens
  never see the back stack; they take navigation callbacks.
- **Use cases** are one class per operation in `domain/usecase/`, named as a verb phrase
  (`GetGroupSummaries`), taking repository interfaces in the constructor and exposing a single
  `operator fun invoke`.
- **Two overloads per screen.** `XScreen(callbacks…)` obtains the ViewModel, collects state with
  `collectAsStateWithLifecycle()` and delegates to a stateless `XScreen(state, callbacks…)` that
  holds all the layout. Navigation is hoisted as callbacks. `groups/GroupsScreen.kt` is the
  reference.
- **Previews.** Every screen and every reusable component has a light and a dark `@Preview`
  (`androidx.compose.ui.tooling.preview.Preview`, in `commonMain`), each wrapping the stateless
  composable in `KokoTheme(darkTheme = false)` / `KokoTheme(darkTheme = true)`. The dark one only
  looks dark where dynamic color resolves.
- **Reusable components** go in `designsystem/component/` once a second screen needs them. They are
  stateless, take plain values or their own UI types (`Avatar`), and never take a ViewModel or a
  domain entity. Composables used by one
  screen stay `private` in that screen's file.
- **Icons** are Material Symbols Outlined vector XMLs in `composeResources/drawable/ic_<name>.xml`
  (SF Symbols in iosApp).
  When adding one from Google's Android export, remove `android:tint="?attr/…"` and replace
  `@android:color/white` with `#FFFFFFFF`: the Compose resources parser crashes at runtime on both.
- **Strings** go in `composeResources/values/strings.xml`, not inline. The React app's string
  catalog is generated from these XML files by `:shared:syncReactStrings` (part of its `npm run
  dev`/`build` sync) and read through `reactApp/src/i18n/`. Additional locales are added as
  `values-<lang>/strings.xml`; both Compose and React pick them up, and
  `:shared:verifyLocalizedStrings` checks keys, placeholders, plural quantities and array lengths
  against the default catalog.
- **App settings** (`AppSettingsRepository` in `:domain`, `SettingsAppSettingsRepository` in `:data`)
  store the default currency under `koko.defaultCurrency` (default `MXN`). Use cases are
  `GetDefaultCurrency` / `SetDefaultCurrency`; new groups start with it, falling back to MXN if the
  stored code is unsupported. `ThemePreference` (`System`/`Light`/`Dark`) is stored under
  `koko.theme` with `GetThemePreference`/`ObserveThemePreference`/`SetThemePreference`; Compose
  observes the flow at `App()` and passes `darkTheme` to `KokoTheme`, while React sets CSS theme
  variables plus MUI light/dark themes. `koko.crashReports` (`GetCrashReportsEnabled`/`SetCrashReportsEnabled`, false by default) says
  whether the Android and iOS apps send crash reports (see Firebase). `NumberLocale` (`System` or a
  fixed list of regions, shared by both UIs) is stored under `koko.numberLocale` with the same three use
  cases; add a region by adding an entry. The Settings screens are `settings/` in `:shared` and
  `reactApp/src/screens/SettingsScreen.tsx`. React language selection (`system`/`en`/`es`) is
  React-only, stored in browser `localStorage` under `koko.language`, and applied immediately by
  `I18nProvider`; Compose and SwiftUI follow the device/browser language via `values-es`.
- **Fonts** go in `composeResources/font/` with their license in `licenses/`: Manrope Bold (the
  wordmark) and Inter Medium (the lockup's tagline), static instances cut from Google Fonts'
  variable fonts with fontTools. Everything else uses `KokoTypography`.

## Design spec (`design/`)

`design/README.md` is the product spec and must be read before implementing any screen. Key points:

- Each `design/*.dc.html` is a screen source: phone portrait (390×844 dp) unless its name says
  otherwise (`WelcomeL`, `WelcomeTablet`, `WelcomeWide`, `GroupsWide`). `design/sizes/` only places
  those sources at other window sizes. Treat them as a spec to rebuild natively in Compose with
  Material 3, not code to port. Layout/styling is the markup inside `<x-dc>`; state, sample data,
  derived values and handlers are in `renderVals()` in the `<script type="text/x-dc">` block.
- Adaptive layouts: the README's table says which source each window size uses. Screens pick one
  with `windowLayout(width, height)` (`designsystem/WindowLayout.kt`, Material's breakpoints:
  height < 480 dp → `Landscape`, else width ≥ 840 → `Wide`, ≥ 600 → `Tablet`, else `Phone`) from
  the space they get (`BoxWithConstraints`). Welcome (`groups/WelcomeContent.kt`) does all four.
  The forms (New/Edit group, New/Edit expense) are full screen with the form centered at
  `FormMaxWidth` (600 dp; `GroupFormContent`, `ExpenseFormContent`, `FormTopBar(maxContentWidth =
  FormTopBarMaxWidth)`), and on `Wide` windows `KokoNavDisplay` opens them as dialogs (group forms
  440 dp wide, expense forms and receipts 480 dp) over the current screen
  (`DialogSceneStrategy` metadata on their entries, decided per composition so a resized window
  switches between the two; a click outside doesn't dismiss them). Expense details shows the
  expense's total, payers and equal shares; its top-bar Edit action pushes
  `EditExpenseRoute`, and deleting from there returns to where the expense was opened from.
  Balance details (`BalanceDetailsRoute`, `GetBalanceDetails`) lists what someone paid, their share
  of each expense and their recorded payments, which add up to the net on the Balances tab; its
  expense lines open Expense details. Group receipt (`GroupReceiptRoute`, `GetGroupReceipt`) shows the
  description, every expense with who paid it and for whom (initials), and the total; its lines open Expense details too.
  Balances receipt (`BalancesReceiptRoute`, on `GetGroupBalances`) prints the Balances tab; nothing on it opens.
  The group list is one column on phones and two in phone landscape (no large title) and on
  tablets. On `Wide` windows it's list-detail: `GroupsListDetail` (`navigation/`) is a
  `SceneStrategy` that, when the back stack ends in `GroupsRoute` or `GroupsRoute, GroupDetailRoute`,
  composes the list's entry with the detail's entry handed to it (`LocalGroupDetailPane` →
  `GroupsScreen(detailPane)`), which draws it in an outlined pane; Group detail there has no back
  arrow (`inPane`). The selected group is still the `GroupDetailRoute`, so links, deletes and
  resizing need nothing special; picking another one replaces it rather than stacking, and the
  first group is picked once if none is.
  At launch, on every window size, the app reopens the group that was open when it was left
  (`KokoNavDisplay` starts the back stack at `GroupsRoute, GroupDetailRoute(last)`): the topmost
  `GroupDetailRoute` is saved on every change (`SetLastOpenedGroup`, Settings key `koko.lastGroup`;
  none when left on the list), and a reopened group this device no longer lists (`IsGroupListed`:
  no "me" for it) is taken off again. The React app does the same through the bridge
  (`getLastOpenedGroup`, `setLastOpenedGroup`, `isGroupListed`): `ReopenLastGroup` in
  `reactApp/src/navigation.ts` opens `/groups/<last>` when the app is opened on `/` (in place of
  it on wide windows, pushed over it on narrow ones), and `GroupsLayout` saves the open group.
- Screens: Welcome, group list (`Main`, `GroupsWide`), new/edit group, group detail with Expenses
  and Balances tabs (and `EmptyGroup`), receipts (`Receipt`: group, balances, balance details),
  history (`History`), new/edit expense. `Balances` is outdated: the Balances tab in `Group`
  replaces it. `design/sizes/` names say the size: `P*` phone portrait, `*L` phone landscape, `*T`
  tablet, `*TL` tablet landscape, `*D` desktop (`Rcpt*` are the receipts).
- Colors in mockups (`{{c.pri}}`, `s0`…`s4`, etc.) are Material `ColorScheme` roles; the mapping
  table is in the README. Don't port the mockup's `scheme()` function. The mockups are rendered from
  the lavender brand seed `#A99BDB`; the app's own fallback scheme isn't regenerated from it yet, so
  exact colors won't match. Participant avatar colors are user-chosen and fixed, not from the scheme.
- Use `MaterialTheme.typography` roles rather than raw px sizes where they match. Icons are Material
  Symbols Outlined referenced by name.
- Data model: `Group` (id, name, description, icon, currency, participants, `meParticipantId`),
  `Participant` (id, name, color; initials derived from name), `Expense` (id, name, icon, date,
  `payers: [{participantId, minorUnits}]`, `beneficiaryIds`, split equally).
- Money is stored as integer minor units (cents), never floating point. Expenses and settlements
  hold only minor units, never a currency: every amount is in its group's `currency`, and
  `Group.money(minorUnits)` makes the `Money` where a group meets its amounts, so changing a group's
  currency relabels them all without a write. Older documents still have a `currency` field, which is
  ignored.
- Balances: an expense's shares come from `Expense.shares`; net = paid − share (+ settlements sent − received). Settle-up is a greedy match of
  debtors to creditors (fewest payments). "Mark paid" stores a `Settlement`; the list shows recorded
  settlements plus suggestions for what's left.

The project is Compose Multiplatform: build screens in `commonMain`, and put Android-only pieces
such as `dynamicLightColorScheme` behind `expect`/`actual` or in `androidMain`.
