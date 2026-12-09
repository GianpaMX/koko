package io.github.gianpamx.koko.firebase

import android.app.Application
import com.google.firebase.FirebasePlatform
import java.io.File
import java.util.Properties

internal actual val firebaseTarget = FirebaseTarget.Desktop

/**
 * On desktop the Android Firebase SDK runs on firebase-java-sdk, which needs a [FirebasePlatform]
 * first. Firestore's cache (SQLite), the SDK's files and its key-value store go in [FirebaseDir]
 * rather than the temp folder or memory, so data survives restarts offline. The store holds the
 * signed-in (anonymous) account: without it, every launch would be someone new, with no groups.
 */
internal actual fun platformFirebaseContext(context: Any?): Any? {
  FirebasePlatform.initializeFirebasePlatform(
    object : FirebasePlatform() {
      private val storage = PropertiesFile(File(FirebaseDir, "platform.properties"))

      override fun store(key: String, value: String) = storage.set(key, value)

      override fun retrieve(key: String): String? = storage[key]

      override fun clear(key: String) = storage.set(key, null)

      override fun log(msg: String) = println(msg)

      override fun getDatabasePath(name: String): File = File(FirebaseDir.apply { mkdirs() }, name)

      override fun getFilesDir(): File = File(FirebaseDir, "files").apply { mkdirs() }
    },
  )
  return Application()
}

/** Where Firebase keeps its files on this computer. */
private val FirebaseDir = File(System.getProperty("user.home"), ".koko/firebase")

/**
 * A key-value store kept in a properties [file], written through on every change. Values can be
 * long (the account's tokens), which rules out java.util.prefs.
 */
private class PropertiesFile(private val file: File) {
  private val properties = Properties().apply {
    if (file.exists()) file.inputStream().use { load(it) }
  }

  @Synchronized
  operator fun get(key: String): String? = properties.getProperty(key)

  @Synchronized
  fun set(key: String, value: String?) {
    if (value == null) properties.remove(key) else properties.setProperty(key, value)
    file.parentFile.mkdirs()
    file.outputStream().use { properties.store(it, "Firebase (firebase-java-sdk) key-value store. Don't edit.") }
  }
}
