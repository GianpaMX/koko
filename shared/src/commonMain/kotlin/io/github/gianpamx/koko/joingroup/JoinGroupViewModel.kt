package io.github.gianpamx.koko.joingroup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.usecase.JoinGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Joins group [groupId] with the invite token from the link the app was opened with. */
class JoinGroupViewModel(
  private val groupId: String,
  private val inviteToken: String,
  private val joinGroup: JoinGroup,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    val isJoining: Boolean = true,
    /** Why joining failed, if it did. */
    val error: Error? = null,
    /** Joined: the screen hands over to the group, which asks who you are. */
    val isJoined: Boolean = false,
  )

  enum class Error {
    /** No such group, or the link was reset since it was shared. */
    Expired,

    /** The server couldn't be reached. */
    Offline,
  }

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  init {
    join()
  }

  /** Tries again, after [Error.Offline]. */
  fun onRetry() {
    if (stateFlow.value.isJoining) return
    join()
  }

  private fun join() {
    stateFlow.update { State(isJoining = true) }
    viewModelScope.launch(dispatchers.io) {
      val result = joinGroup(groupId, inviteToken)
      withContext(dispatchers.main) {
        stateFlow.value = when (result) {
          JoinResult.Joined -> State(isJoining = false, isJoined = true)
          JoinResult.InvalidInvite -> State(isJoining = false, error = Error.Expired)
          JoinResult.Offline -> State(isJoining = false, error = Error.Offline)
        }
      }
    }
  }
}
