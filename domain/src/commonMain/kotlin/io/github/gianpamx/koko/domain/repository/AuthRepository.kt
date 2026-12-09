package io.github.gianpamx.koko.domain.repository

/**
 * Who is using the app, as far as the server is concerned: an anonymous account per app install,
 * kept across restarts. Implemented outside the domain.
 */
interface AuthRepository {
  /** The account's id, or null if there's none yet ([signIn] hasn't succeeded on this install). */
  val uid: String?

  /** Makes sure there's an account, creating one the first time (which needs the network); returns its id. */
  suspend fun signIn(): String
}
