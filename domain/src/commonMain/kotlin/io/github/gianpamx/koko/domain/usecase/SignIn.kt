package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.AuthRepository

/**
 * Makes sure this install has its account, which every read and write needs. It takes the network
 * only the first time; after that the account is kept on the device.
 */
class SignIn(private val authRepository: AuthRepository) {
  /** Whether there's an account already, so nothing needs to wait. */
  val isSignedIn: Boolean get() = authRepository.uid != null

  suspend operator fun invoke(): String = authRepository.signIn()
}
