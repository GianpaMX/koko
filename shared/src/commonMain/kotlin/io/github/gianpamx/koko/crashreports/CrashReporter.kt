package io.github.gianpamx.koko.crashreports

/** Sends crash reports, where the platform can: only Android, through Firebase Crashlytics. */
interface CrashReporter {
  /** Whether this platform reports crashes at all; Settings offers the switch only then. */
  val available: Boolean

  /** Turns reporting on or off for this and later launches; does nothing where it isn't available. */
  fun setEnabled(enabled: Boolean)
}

/** This platform's [CrashReporter]. */
internal expect fun platformCrashReporter(): CrashReporter
