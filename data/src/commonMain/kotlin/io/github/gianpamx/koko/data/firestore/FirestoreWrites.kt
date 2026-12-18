package io.github.gianpamx.koko.data.firestore

import io.github.gianpamx.koko.AppDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Starts Firestore writes without waiting for the server, so saving works offline. A GitLive write
 * (`set`, `delete`, `commit`) applies to the local cache, where every listener sees it at once, and
 * then suspends until the server acknowledges it, which never happens offline. [write] runs the
 * block until that first suspension before it returns, so writes reach the cache in order. Only the
 * wait for the server goes on in the background, and the SDK retries it when the device reconnects.
 */
class FirestoreWrites(dispatchers: AppDispatchers) {
  private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)

  fun write(block: suspend () -> Unit) {
    scope.launch(start = CoroutineStart.UNDISPATCHED) {
      try {
        block()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // Nothing waits for it any more. Firestore rolls a rejected write back from the cache.
        println("Firestore write failed: $e")
      }
    }
  }
}
