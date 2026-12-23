package io.github.gianpamx.koko.bridge

import kotlin.experimental.ExperimentalNativeApi

/**
 * A Kotlin exception nobody catches ends the app inside the Kotlin runtime, where a crash report
 * would only show an abort. This hands it to Swift first (the iOS app records it with Crashlytics),
 * then ends the app as Kotlin would have.
 */
object UnhandledKotlinExceptions {
  /**
   * Calls [handler] with the exception's class name, its message and its stack trace, one frame a
   * line, before the app ends. Only the last handler installed is called.
   */
  @OptIn(ExperimentalNativeApi::class)
  fun install(handler: (name: String, message: String, frames: List<String>) -> Unit) {
    setUnhandledExceptionHook { throwable ->
      runCatching {
        handler(
          throwable::class.qualifiedName ?: "Throwable",
          throwable.message.orEmpty(),
          throwable.getStackTrace().toList(),
        )
      }
      terminateWithUnhandledException(throwable)
    }
  }
}
