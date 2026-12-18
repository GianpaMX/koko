package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import io.github.gianpamx.koko.domain.IdGenerator

/**
 * Firestore auto-ids for documents of [collection] (one of `FirestoreCollections`). They're made on
 * the device, without a network call, and are unique enough to never collide across devices.
 */
class FirestoreIdGenerator(private val collection: String) : IdGenerator {
  override fun newId(): String = Firebase.firestore.collection(collection).document.id
}
