package io.github.gianpamx.koko.data.firestore

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FirestoreQueriesTest {
  @Test
  fun onlyTheServerSaysADocumentIsGone() {
    assertTrue(isGoneFromServer(exists = false, isFromCache = false, hasPendingWrites = false))
    assertFalse(isGoneFromServer(exists = true, isFromCache = false, hasPendingWrites = false))
    // Offline, or before the server answers.
    assertFalse(isGoneFromServer(exists = false, isFromCache = true, hasPendingWrites = false))
    // The server hasn't seen what this device did yet.
    assertFalse(isGoneFromServer(exists = false, isFromCache = false, hasPendingWrites = true))
  }
}
