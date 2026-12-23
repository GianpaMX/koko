package io.github.gianpamx.koko

import android.app.Application
import io.github.gianpamx.koko.firebase.initializeFirebase

/** Starts Firebase with the process, so Crashlytics also catches crashes before the first screen. */
class KokoApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    initializeFirebase(this)
  }
}
