@file:OptIn(kotlin.js.ExperimentalJsExport::class)

package io.github.gianpamx.koko.bridge

import kotlin.js.JsExport
import kotlinx.coroutines.Job

/** A live subscription to a Flow-backed use case. Cancel it when the screen goes away. */
@JsExport
class Subscription internal constructor(private val job: Job) {
  fun cancel() {
    job.cancel()
  }
}
