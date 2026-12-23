package io.github.gianpamx.koko.crashreports

import android.content.pm.ApplicationInfo
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics

internal actual fun platformCrashReporter(): CrashReporter = CrashlyticsReporter

/**
 * Crashlytics starts off (the manifest's `firebase_crashlytics_collection_enabled`); this turns it on
 * only in release builds, so debug builds never report. Crashlytics keeps the choice across launches.
 * While it's off, Crashlytics still keeps crashes on the device to send later: those are deleted, so
 * turning it on never sends a crash from before.
 */
private object CrashlyticsReporter : CrashReporter {
  override val available = true

  override fun setEnabled(enabled: Boolean) {
    val context = FirebaseApp.getInstance().applicationContext
    val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val on = enabled && !debuggable
    val crashlytics = FirebaseCrashlytics.getInstance()
    crashlytics.isCrashlyticsCollectionEnabled = on
    if (!on) crashlytics.deleteUnsentReports()
  }
}
