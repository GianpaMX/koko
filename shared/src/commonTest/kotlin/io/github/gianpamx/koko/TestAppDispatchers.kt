package io.github.gianpamx.koko

import kotlinx.coroutines.CoroutineDispatcher

/** Runs everything on [dispatcher], normally a test dispatcher sharing the test's scheduler. */
class TestAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
  override val main: CoroutineDispatcher = dispatcher
  override val io: CoroutineDispatcher = dispatcher
  override val default: CoroutineDispatcher = dispatcher
}
