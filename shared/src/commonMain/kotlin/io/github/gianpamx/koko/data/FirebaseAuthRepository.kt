package io.github.gianpamx.koko.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import io.github.gianpamx.koko.domain.repository.AuthRepository

/**
 * An anonymous Firebase account per app install. The SDK keeps it on the device (and on desktop in
 * java.util.prefs, see `KokoFirebase.jvm.kt`), so it's created once, the first time there's a
 * network. Firebase is looked up on each call, so building this needs no initialized Firebase.
 */
class FirebaseAuthRepository : AuthRepository {
  override val uid: String? get() = Firebase.auth.currentUser?.uid

  override suspend fun signIn(): String =
    uid ?: checkNotNull(Firebase.auth.signInAnonymously().user) { "Anonymous sign-in returned no user" }.uid
}
