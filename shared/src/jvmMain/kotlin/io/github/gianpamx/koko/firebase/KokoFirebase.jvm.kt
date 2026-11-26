package io.github.gianpamx.koko.firebase

import android.app.Application
import com.google.firebase.FirebasePlatform
import java.io.File

internal actual val firebaseTarget = FirebaseTarget.Desktop

/**
 * On desktop the Android Firebase SDK runs on firebase-java-sdk, which needs a [FirebasePlatform]
 * first. Firestore's cache (SQLite) and the SDK's files go in [FirebaseDir] rather than the temp
 * folder, so data survives restarts offline. Only the platform's key-value store is in memory.
 */
internal actual fun platformFirebaseContext(context: Any?): Any? {
  FirebasePlatform.initializeFirebasePlatform(
    object : FirebasePlatform() {
      private val storage = mutableMapOf<String, String>()

      override fun store(key: String, value: String) {
        storage[key] = value
      }

      override fun retrieve(key: String): String? = storage[key]

      override fun clear(key: String) {
        storage.remove(key)
      }

      override fun log(msg: String) = println(msg)

      override fun getDatabasePath(name: String): File = File(FirebaseDir.apply { mkdirs() }, name)

      override fun getFilesDir(): File = File(FirebaseDir, "files").apply { mkdirs() }
    },
  )
  return Application()
}

/** Where Firebase keeps its files on this computer. */
private val FirebaseDir = File(System.getProperty("user.home"), ".koko/firebase")
