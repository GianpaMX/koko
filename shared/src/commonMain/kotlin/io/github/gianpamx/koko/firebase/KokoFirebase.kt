package io.github.gianpamx.koko.firebase

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.firestoreSettings
import dev.gitlive.firebase.firestore.persistentCacheSettings
import dev.gitlive.firebase.initialize

private var initialized = false

/**
 * Connects to Koko's Firebase project with this platform's settings from `firebase.properties`.
 * Each launcher calls it once before `App()`; later calls do nothing.
 *
 * @param context the Android application context; ignored on other platforms.
 */
fun initializeFirebase(context: Any? = null) {
  if (initialized) return
  val options = checkNotNull(firebaseOptions(firebaseTarget)) {
    "Firebase isn't configured: copy firebase.properties.template to firebase.properties and fill it in"
  }
  // The iOS SDK aborts the process (an NSException Kotlin can't catch) on another platform's app id.
  check(firebaseTarget != FirebaseTarget.Ios || ":ios:" in options.applicationId) {
    "iOS needs its own Firebase app: register one and set ios.applicationId and ios.apiKey in firebase.properties"
  }
  // Options are passed explicitly on every platform, so no google-services.json or plist is needed.
  Firebase.initialize(platformFirebaseContext(context), options)
  // A cache on disk, so data and pending writes survive restarts offline: the default on Android
  // and iOS, IndexedDB on web (in memory otherwise) and SQLite in ~/.koko/firebase on desktop.
  // It has to be set before anything uses Firestore.
  Firebase.firestore.settings = firestoreSettings { cacheSettings = persistentCacheSettings { } }
  initialized = true
}

/** The platforms Firebase registers apps for; `firebase.properties` can set each one's id and key. */
internal enum class FirebaseTarget { Android, Desktop, Ios, Web }

/** The platform this build runs on. */
internal expect val firebaseTarget: FirebaseTarget

/** What `Firebase.initialize` expects as its context on this platform. */
internal expect fun platformFirebaseContext(context: Any?): Any?
