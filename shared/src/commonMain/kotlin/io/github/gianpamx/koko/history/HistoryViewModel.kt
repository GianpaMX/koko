package io.github.gianpamx.koko.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.ToLocal
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.HistoryDay
import io.github.gianpamx.koko.designsystem.component.HistoryEntry
import io.github.gianpamx.koko.domain.usecase.GetGroupHistory
import io.github.gianpamx.koko.domain.usecase.GroupHistory
import io.github.gianpamx.koko.mapper.HistoryMapper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryViewModel(
  private val groupId: String,
  private val getGroupHistory: GetGroupHistory,
  private val currencyRepository: CurrencyRepository,
  private val today: Today,
  private val toLocal: ToLocal,
  private val dispatchers: AppDispatchers,
) : ViewModel() {
  data class State(
    /** Null while the history loads. */
    val days: List<Day>? = null,
    /** There are older entries to ask for. */
    val hasMore: Boolean = false,
    /** Nothing was recorded at first: the group is older than histories. */
    val isOlderThanHistory: Boolean = false,
    /** The server hasn't answered yet, so older entries may be missing. */
    val isUpToDate: Boolean = true,
    /** It's taking long to answer, so it's worth saying. */
    val isLate: Boolean = false,
    /** The group no longer exists; the screen then navigates back. */
    val isNotFound: Boolean = false,
  )

  data class Day(val day: HistoryDay, val entries: List<HistoryEntry>)

  private val stateFlow = MutableStateFlow(State())
  val state: StateFlow<State> = stateFlow

  private val limit = MutableStateFlow(PageSize)

  init {
    viewModelScope.launch(dispatchers.io) {
      @OptIn(ExperimentalCoroutinesApi::class)
      limit.flatMapLatest { getGroupHistory(groupId, it) }.collect { history ->
        val state = history?.toState() ?: State(isNotFound = true)
        withContext(dispatchers.main) { stateFlow.value = state }
      }
    }
  }

  fun onShowMore() = limit.update { it + PageSize }

  private fun GroupHistory.toState(): State {
    val mapper = HistoryMapper(currencyRepository, toLocal, today())
    return State(
      days = items.map { mapper.toHistoryEntry(it) }.groupByDay(),
      hasMore = hasMore,
      isOlderThanHistory = isOlderThanHistory,
      isUpToDate = isUpToDate,
      isLate = isLate,
    )
  }

  private companion object {
    const val PageSize = 50
  }
}

/** Keeps the order: entries waiting to sync come first, even if that puts an older day on top. */
private fun List<HistoryEntry>.groupByDay(): List<HistoryViewModel.Day> =
  fold(emptyList<HistoryViewModel.Day>()) { days, entry ->
    val last = days.lastOrNull()
    if (last?.day == entry.day) {
      days.dropLast(1) + last.copy(entries = last.entries + entry)
    } else {
      days + HistoryViewModel.Day(entry.day, listOf(entry))
    }
  }
