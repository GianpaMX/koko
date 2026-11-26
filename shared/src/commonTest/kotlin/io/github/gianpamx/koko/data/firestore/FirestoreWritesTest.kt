package io.github.gianpamx.koko.data.firestore

import io.github.gianpamx.koko.TestAppDispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FirestoreWritesTest {
  private val dispatcher = StandardTestDispatcher()
  private val writes = FirestoreWrites(TestAppDispatchers(dispatcher))

  @Test
  fun startsTheWriteBeforeReturningButDoesNotWaitForTheServer() = runTest(dispatcher) {
    val steps = mutableListOf<String>()
    val server = CompletableDeferred<Unit>()

    writes.write {
      steps += "applied locally"
      server.await()
      steps += "acknowledged"
    }

    assertEquals(listOf("applied locally"), steps)
    server.complete(Unit)
    advanceUntilIdle()
    assertEquals(listOf("applied locally", "acknowledged"), steps)
  }

  @Test
  fun aFailedWriteDoesNotStopTheNextOnes() = runTest(dispatcher) {
    val steps = mutableListOf<String>()

    writes.write { error("rejected") }
    advanceUntilIdle()
    writes.write { steps += "next" }

    assertEquals(listOf("next"), steps)
  }
}
