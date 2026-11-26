package io.github.gianpamx.koko.firebase

import android.app.Application
import com.google.firebase.FirebasePlatform

internal actual val firebaseTarget = FirebaseTarget.Desktop

/**
 * On desktop the Android Firebase SDK runs on firebase-java-sdk, which needs a [FirebasePlatform]
 * first. Its key-value store is in memory for now, so nothing it keeps survives a restart.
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
    },
  )
  return Application()
}
