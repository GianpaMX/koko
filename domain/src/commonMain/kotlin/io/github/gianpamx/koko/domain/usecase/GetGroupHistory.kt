package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityLog
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.ActivityRepository
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration.Companion.seconds

/** An entry of a group's history with what it takes to show it. */
data class HistoryItem(
  val entry: ActivityEntry,
  /** Who did it, as the group has them now; null if it can't be told, or they're gone from the group. */
  val actor: Participant?,
  /** Whether it's about an expense that's still there. */
  val hasExpense: Boolean,
)

/** [items] are newest first. */
data class GroupHistory(
  val items: List<HistoryItem>,
  /** Whether there may be older ones. */
  val hasMore: Boolean,
  /** See [ActivityLog.isUpToDate]. */
  val isUpToDate: Boolean,
  /** It has been out of date for long enough to say so; normally the server answers right away. */
  val isLate: Boolean = false,
) {
  /** It's all that was recorded, and it doesn't go back to the group's start: the group is older than histories. */
  val isOlderThanHistory: Boolean
    get() = isUpToDate && !hasMore && items.none { it.entry.event.type == ActivityType.GroupCreated }
}

/**
 * The latest entries of group [groupId]'s history, emitted again whenever they change. Emits null if
 * there's no such group.
 */
class GetGroupHistory(
  private val groupRepository: GroupRepository,
  private val expenseRepository: ExpenseRepository,
  private val activityRepository: ActivityRepository,
) {
  @OptIn(ExperimentalCoroutinesApi::class)
  operator fun invoke(groupId: String, limit: Int): Flow<GroupHistory?> = combine(
    groupRepository.observeGroup(groupId),
    groupRepository.observeMembers(groupId),
    expenseRepository.observeExpenses(groupId),
    activityRepository.observeActivity(groupId, limit),
  ) { group, members, expenses, log ->
    group ?: return@combine null
    GroupHistory(
      items = group.historyOf(log.entries, members, expenses.map { it.id }.toSet()),
      hasMore = log.entries.size >= limit,
      isUpToDate = log.isUpToDate,
    )
  }.distinctUntilChanged().transformLatest { history ->
    emit(history)
    if (history?.isUpToDate == false) {
      delay(LateAfter)
      emit(history.copy(isLate = true))
    }
  }

  private companion object {
    val LateAfter = 2.seconds
  }
}

/** Everything done to expense [expenseId], newest first, emitted again whenever it changes. */
class GetExpenseHistory(
  private val groupRepository: GroupRepository,
  private val activityRepository: ActivityRepository,
) {
  operator fun invoke(groupId: String, expenseId: String): Flow<List<HistoryItem>> = combine(
    groupRepository.observeGroup(groupId),
    groupRepository.observeMembers(groupId),
    activityRepository.observeExpenseActivity(groupId, expenseId),
  ) { group, members, entries ->
    group?.historyOf(entries, members, expenseIds = setOf(expenseId)).orEmpty()
  }.distinctUntilChanged()
}

/**
 * [entries] (newest first) with who did each: who the account had said it was or, if it hadn't yet
 * (as when joining), who it said it was next. Saying it for the first time is only used for that;
 * on its own it would just repeat that someone joined.
 */
internal fun Group.historyOf(
  entries: List<ActivityEntry>,
  members: List<Member>,
  expenseIds: Set<String>,
): List<HistoryItem> {
  val participantsById = participants.associateBy { it.id }
  // From the newest entry to the oldest, so it always has who each account said it was next.
  val nextIds = members.associate { it.uid to it.participantId }.toMutableMap()
  return entries.map { entry ->
    val actorId = entry.participantId ?: nextIds[entry.uid]
    if (actorId != null) nextIds[entry.uid] = actorId
    HistoryItem(entry, participantsById[actorId], hasExpense = entry.event.expenseId in expenseIds)
  }.filterNot { it.entry.event.type == ActivityType.IdentityChanged && it.entry.event.from == null }
}
