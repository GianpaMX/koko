package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeMeParticipantRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.entity.ActivityChange
import io.github.gianpamx.koko.domain.entity.ActivityChangeKind
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.oaxaca
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What each use case that changes something goes down as in the history. */
class ActivityEventsTest {
  private val dinner = testExpense("dinner", oaxaca.id, 40_000, "ana", listOf("ana", "luis"))
  private val groups = FakeGroupRepository(listOf(oaxaca.copy(isOwner = true)))
  private val expenses = FakeExpenseRepository(listOf(dinner))
  private val settlements = FakeSettlementRepository()
  private val me = FakeMeParticipantRepository(mapOf(oaxaca.id to "ana"))

  private fun mxn(minorUnits: Long) = Money(minorUnits, "MXN")

  private val draft = ExpenseDraft(
    oaxaca.id, "dinner", dinner.icon, dinner.date, listOf(DraftPayer("ana", 40_000)), setOf("ana", "luis"),
  )

  private val edit = GroupEdit(
    oaxaca.id, oaxaca.name, oaxaca.description, oaxaca.icon, oaxaca.currency,
    oaxaca.participants.map { EditedParticipant(it.id, it.name, it.color) },
    meIndex = 0,
  )

  @Test
  fun expenses() = runTest {
    CreateExpense(groups, expenses) { "new" }(draft)
    UpdateExpense(groups, expenses)(oaxaca.id, "dinner", draft)
    UpdateExpense(groups, expenses)(oaxaca.id, "dinner", draft.copy(name = "Supper"))
    DeleteExpense(groups, expenses)(oaxaca.id, "dinner")
    DeleteExpense(groups, expenses)(oaxaca.id, "dinner")

    assertEquals(
      listOf(
        ActivityEvent(ActivityType.ExpenseAdded, "new", "dinner", mxn(40_000)),
        ActivityEvent(
          ActivityType.ExpenseChanged, "dinner", "Supper",
          changes = listOf(ActivityChange(ActivityChangeKind.Name, from = "dinner", to = "Supper")),
        ),
        ActivityEvent(ActivityType.ExpenseDeleted, "dinner", "Supper", mxn(40_000)),
      ),
      expenses.events,
    )
  }

  @Test
  fun payments() = runTest {
    RecordSettlement(groups, settlements) { "s1" }(oaxaca.id, "luis", "ana", 20_000)
    DeleteSettlement(groups, settlements)(oaxaca.id, "s1")
    DeleteSettlement(groups, settlements)(oaxaca.id, "s1")

    assertEquals(
      listOf(ActivityType.PaymentRecorded, ActivityType.PaymentUndone).map {
        ActivityEvent(it, amount = mxn(20_000), from = "Luis Méndez", to = "Ana López")
      },
      settlements.events,
    )
  }

  @Test
  fun groupEdits() = runTest {
    val updateGroup = UpdateGroup(groups, me, expenses, settlements) { "new" }
    updateGroup(edit)
    assertEquals(emptyList(), groups.events)

    updateGroup(edit.copy(name = "Puebla", meIndex = 1))
    assertEquals(
      listOf(
        ActivityEvent(
          ActivityType.GroupChanged, name = "Puebla",
          changes = listOf(ActivityChange(ActivityChangeKind.Name, from = oaxaca.name, to = "Puebla")),
        ),
        ActivityEvent(ActivityType.IdentityChanged, from = "Ana López"),
      ),
      groups.events,
    )
  }

  @Test
  fun creatingAGroup() = runTest {
    CreateGroup(groups, me, { "flat" }, { "p" })(
      NewGroup("Flat", "", GroupIcon.Home, "MXN", listOf(NewParticipant("Ana", AvatarColor.Pink)), 0),
    )
    assertEquals(listOf(ActivityEvent(ActivityType.GroupCreated, name = "Flat")), groups.events)
  }

  @Test
  fun access() = runTest {
    groups.members.value = mapOf(oaxaca.id to listOf(Member("other", "luis", isMe = false)))
    RemoveMember(groups)(oaxaca.id, "other")
    ResetInviteLink(groups)(oaxaca.id)
    DeleteGroup(groups, me)(oaxaca.id)
    JoinGroup(groups)(oaxaca.id, "token")
    AddMeParticipant(groups, me) { "eva" }(oaxaca.id, "Eva")
    SetMeParticipant(groups, me)(oaxaca.id, "eva")
    SetMeParticipant(groups, me)(oaxaca.id, "luis")

    assertEquals(
      listOf(
        ActivityEvent(ActivityType.MemberRemoved, name = "Luis Méndez"),
        ActivityEvent(ActivityType.LinkReset),
        ActivityEvent(ActivityType.Left),
        ActivityEvent(ActivityType.Joined),
        ActivityEvent(
          ActivityType.GroupChanged, name = oaxaca.name,
          changes = listOf(ActivityChange(ActivityChangeKind.ParticipantAdded, "Eva")),
        ),
        ActivityEvent(ActivityType.IdentityChanged),
        ActivityEvent(ActivityType.IdentityChanged, from = "Eva"),
      ),
      groups.events,
    )
  }
}
