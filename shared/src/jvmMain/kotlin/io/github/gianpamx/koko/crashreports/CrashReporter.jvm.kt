package io.github.gianpamx.koko.crashreports

/** Desktop sends no crash reports. */
internal actual fun platformCrashReporter(): CrashReporter = object : CrashReporter {
  override val available = false

  override fun setEnabled(enabled: Boolean) = Unit
}
