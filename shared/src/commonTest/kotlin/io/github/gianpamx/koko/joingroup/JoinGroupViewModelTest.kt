package io.github.gianpamx.koko.joingroup

import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.usecase.JoinGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class JoinGroupViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeGroupRepository()

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded() =
    JoinGroupViewModel("trip", "t0k3n", JoinGroup(repository), TestAppDispatchers(dispatcher)).also { advanceUntilIdle() }

  @Test
  fun joinsWithTheLinksTokenRightAway() = runTest(dispatcher) {
    val viewModel = JoinGroupViewModel("trip", "t0k3n", JoinGroup(repository), TestAppDispatchers(dispatcher))
    assertEquals(JoinGroupViewModel.State(isJoining = true), viewModel.state.value)

    advanceUntilIdle()

    assertEquals(listOf("trip" to "t0k3n"), repository.joined)
    assertEquals(JoinGroupViewModel.State(isJoining = false, isJoined = true), viewModel.state.value)
  }

  @Test
  fun aResetLinkCantJoin() = runTest(dispatcher) {
    repository.joinResult = JoinResult.InvalidInvite

    assertEquals(JoinGroupViewModel.Error.Expired, loaded().state.value.error)
  }

  @Test
  fun offlineItCanTryAgain() = runTest(dispatcher) {
    repository.joinResult = JoinResult.Offline
    val viewModel = loaded()
    assertEquals(JoinGroupViewModel.Error.Offline, viewModel.state.value.error)

    repository.joinResult = JoinResult.Joined
    viewModel.onRetry()
    advanceUntilIdle()

    assertEquals(2, repository.joined.size)
    assertEquals(true, viewModel.state.value.isJoined)
  }
}
