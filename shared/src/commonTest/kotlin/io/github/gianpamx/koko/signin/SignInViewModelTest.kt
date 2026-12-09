package io.github.gianpamx.koko.signin

import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.domain.repository.AuthRepository
import io.github.gianpamx.koko.domain.usecase.SignIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SignInViewModelTest {
  private val dispatcher = StandardTestDispatcher()

  /** Signs in unless [isOffline]; counts the attempts. */
  private class FakeAuthRepository(override var uid: String? = null) : AuthRepository {
    var isOffline = false
    var attempts = 0

    override suspend fun signIn(): String {
      attempts++
      if (isOffline) error("offline")
      return uid ?: "new-uid".also { uid = it }
    }
  }

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  @Test
  fun anInstallThatHasItsAccountDoesntWait() = runTest(dispatcher) {
    val auth = FakeAuthRepository(uid = "kept")

    val viewModel = SignInViewModel(SignIn(auth), TestAppDispatchers(dispatcher))

    assertEquals(SignInViewModel.State(isSignedIn = true), viewModel.state.value)
    advanceUntilIdle()
    assertEquals(0, auth.attempts)
  }

  @Test
  fun theFirstLaunchSignsInAndCanRetryOffline() = runTest(dispatcher) {
    val auth = FakeAuthRepository().apply { isOffline = true }
    val viewModel = SignInViewModel(SignIn(auth), TestAppDispatchers(dispatcher))
    advanceUntilIdle()
    assertEquals(SignInViewModel.State(isFailed = true), viewModel.state.value)

    auth.isOffline = false
    viewModel.onRetry()
    advanceUntilIdle()

    assertEquals(SignInViewModel.State(isSignedIn = true), viewModel.state.value)
    assertEquals("new-uid", auth.uid)
  }
}
