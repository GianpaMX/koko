package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeActivityRepository
import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GetGroupHistoryTest {
  private val dinner = testExpense("dinner", oaxaca.id, 40_000)
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val activity = FakeActivityRepository()
  private val getGroupHistory = GetGroupHistory(groups, FakeExpenseRepository(listOf(dinner)), activity)

  private fun entry(id: String, event: ActivityEvent, participantId: String? = null, uid: String = "u") =
    ActivityEntry(id, uid, participantId, event, Instant.fromEpochSeconds(0), null)

  private suspend fun history(limit: Int = 50) = getGroupHistory(oaxaca.id, limit).first()!!

  private suspend fun actors() = history().items.map { it.entry.id to it.actor?.id }

  @Test
  fun joiningIsByWhoeverTheySaidTheyWereNext() = runTest {
    activity.entries.value = listOf(
      entry("switched", ActivityEvent(ActivityType.IdentityChanged, from = "Diego Paredes"), "luis"),
      entry("identified", ActivityEvent(ActivityType.IdentityChanged), "diego"),
      entry("joined", ActivityEvent.joined()),
    )

    assertEquals(listOf("switched" to "luis", "joined" to "diego"), actors())
  }

  @Test
  fun withoutALaterEntryItIsWhoTheMemberIsNow() = runTest {
    activity.entries.value = listOf(entry("joined", ActivityEvent.joined()), entry("other", ActivityEvent.joined(), uid = "v"))
    groups.members.value = mapOf(oaxaca.id to listOf(Member("u", "sofia", isMe = false)))

    assertEquals(listOf("joined" to "sofia", "other" to null), actors())
  }

  @Test
  fun knowsWhichExpensesAreStillThereAndWhetherThereIsMore() = runTest {
    activity.entries.value = listOf(
      entry("a", ActivityEvent.expenseAdded(oaxaca, dinner), "ana"),
      entry("b", ActivityEvent.expenseDeleted(oaxaca, dinner.copy(id = "gone")), "ana"),
      entry("c", ActivityEvent.linkReset(), "ana"),
    )

    assertEquals(listOf(true, false, false), history().items.map { it.hasExpense })
    assertEquals(false, history().hasMore)
    assertEquals(true, history(limit = 2).hasMore)
    assertEquals(
      listOf("a"),
      GetExpenseHistory(groups, activity)(oaxaca.id, "dinner").first().map { it.entry.id },
    )
  }

  @Test
  fun isOnlyLateWhenTheServerTakesLong() = runTest {
    activity.isUpToDate.value = false
    val seen = mutableListOf<Pair<Boolean, Boolean>>()
    backgroundScope.launch { getGroupHistory(oaxaca.id, 50).collect { seen += it!!.isUpToDate to it.isLate } }

    advanceTimeBy(500)
    activity.isUpToDate.value = true
    advanceTimeBy(10_000)
    assertEquals(listOf(false to false, true to false), seen)

    seen.clear()
    activity.isUpToDate.value = false
    advanceTimeBy(10_000)
    assertEquals(listOf(false to false, false to true), seen)
  }

  @Test
  fun isNullWithoutTheGroup() = runTest {
    assertNull(getGroupHistory("nowhere", 50).first())
  }
}
