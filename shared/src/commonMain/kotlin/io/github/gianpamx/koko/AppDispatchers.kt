package io.github.gianpamx.koko

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * The dispatchers the app launches coroutines on. Take this in a constructor instead of using
 * [Dispatchers] directly, so tests can substitute a test dispatcher.
 */
interface AppDispatchers {
  val main: CoroutineDispatcher
  val io: CoroutineDispatcher
  val default: CoroutineDispatcher
}

object DefaultAppDispatchers : AppDispatchers {
  override val main: CoroutineDispatcher get() = Dispatchers.Main
  override val io: CoroutineDispatcher get() = ioDispatcher
  override val default: CoroutineDispatcher get() = Dispatchers.Default
}

/** `Dispatchers.IO` where the platform has one; `Dispatchers.Default` on the single-threaded web. */
internal expect val ioDispatcher: CoroutineDispatcher
