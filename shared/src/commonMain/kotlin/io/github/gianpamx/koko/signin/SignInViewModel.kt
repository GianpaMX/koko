package io.github.gianpamx.koko.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.domain.usecase.SignIn
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Makes sure this install has its account before anything reads or writes a group. That's instant
 * after the first launch; the first one needs the network.
 */
class SignInViewModel(
  private val signIn: SignIn,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val isSignedIn: Boolean = false,
    /** Signing in failed (offline, most likely); [onRetry] tries again. */
    val isFailed: Boolean = false,
  )

  private val stateFlow = MutableStateFlow(State(isSignedIn = signIn.isSignedIn))
  val state: StateFlow<State> = stateFlow

  init {
    if (!stateFlow.value.isSignedIn) start()
  }

  fun onRetry() {
    if (stateFlow.value.isFailed) start()
  }

  private fun start() {
    stateFlow.value = State()
    viewModelScope.launch(dispatchers.io) {
      val signedIn = try {
        signIn()
        true
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        println("Sign-in failed: $e")
        false
      }
      withContext(dispatchers.main) { stateFlow.value = State(isSignedIn = signedIn, isFailed = !signedIn) }
    }
  }
}
