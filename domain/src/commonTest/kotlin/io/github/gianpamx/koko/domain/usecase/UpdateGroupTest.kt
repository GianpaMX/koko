package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeExpenseRepository
import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeMeParticipantRepository
import io.github.gianpamx.koko.domain.FakeSettlementRepository
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.testExpense
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class UpdateGroupTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val original = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis), ana.id)
  private val repository = FakeGroupRepository(listOf(original))
  // Ana has paid for something, so she's locked; Luis isn't.
  private val expenses = FakeExpenseRepository(listOf(testExpense("dinner", "trip", 1_000, payerId = ana.id)))
  private val settlements = FakeSettlementRepository()
  private val me = FakeMeParticipantRepository(mapOf("trip" to "ana"))
  private var nextId = 0
  private val updateGroup = UpdateGroup(repository, me, expenses, settlements, IdGenerator { "new${nextId++}" })

  private val valid = GroupEdit(
    id = "trip",
    name = " Oaxaca ",
    description = " Long weekend ",
    icon = GroupIcon.Flight,
    currency = "EUR",
    participants = listOf(
      EditedParticipant(ana.id, "Ana López", AvatarColor.Green),
      EditedParticipant(luis.id, "Luis Méndez", AvatarColor.Blue),
      EditedParticipant(null, " Sofía Ruiz ", AvatarColor.Orange),
    ),
    meIndex = 2,
  )

  @Test
  fun storesTheChangesKeepingIdsAndGivingNewParticipantsOne() = runTest {
    val group = updateGroup(valid)

    val expected = Group(
      id = "trip",
      name = "Oaxaca",
      description = "Long weekend",
      icon = GroupIcon.Flight,
      currency = "EUR",
      participants = listOf(
        ana.copy(color = AvatarColor.Green),
        luis,
        Participant("new0", "Sofía Ruiz", AvatarColor.Orange),
      ),
      meParticipantId = "new0",
    )
    assertEquals(expected, group)
    assertEquals(listOf(expected), repository.updated)
    assertEquals(mapOf("trip" to "new0"), me.ids.value)
    assertEquals(listOf("trip" to "new0"), repository.myParticipants)
  }

  @Test
  fun removesAParticipantWithoutExpenses() = runTest {
    val group = updateGroup(valid.copy(participants = valid.participants.take(1), meIndex = 0))

    assertEquals(listOf(ana.id), group.participants.map { it.id })
  }

  @Test
  fun rejectsRemovingAParticipantWithExpenses() = runTest {
    assertFailsWith<IllegalArgumentException> {
      updateGroup(valid.copy(participants = valid.participants.drop(1), meIndex = 0))
    }
    assertTrue(repository.updated.isEmpty())
  }

  @Test
  fun rejectsRemovingAParticipantWhoSettledUp() = runTest {
    settlements.settlements.value = listOf(Settlement("s", "trip", ana.id, luis.id, Money(500, "MXN")))

    assertFailsWith<IllegalArgumentException> {
      updateGroup(valid.copy(participants = valid.participants.take(1), meIndex = 0))
    }
    assertTrue(repository.updated.isEmpty())
  }

  @Test
  fun rejectsABlankNameOrParticipantName() = runTest {
    assertFailsWith<IllegalArgumentException> { updateGroup(valid.copy(name = " ")) }
    assertFailsWith<IllegalArgumentException> {
      updateGroup(valid.copy(participants = valid.participants + EditedParticipant(null, " ", AvatarColor.Gray)))
    }
    assertTrue(repository.updated.isEmpty())
    assertEquals(mapOf("trip" to "ana"), me.ids.value)
  }

  @Test
  fun rejectsAMeIndexOutsideTheParticipants() = runTest {
    assertFailsWith<IllegalArgumentException> { updateGroup(valid.copy(meIndex = 3)) }
    assertFailsWith<IllegalArgumentException> { updateGroup(valid.copy(meIndex = -1)) }
  }
}
