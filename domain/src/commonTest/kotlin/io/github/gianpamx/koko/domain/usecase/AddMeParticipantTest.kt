package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeMeParticipantRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AddMeParticipantTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  // Shared from another device, which doesn't have this person on its list.
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis), meParticipantId = null)
  private val groups = FakeGroupRepository(listOf(trip))
  private val me = FakeMeParticipantRepository()
  private val addMeParticipant = AddMeParticipant(groups, me) { "new" }

  @Test
  fun addsTheTrimmedNameAsAParticipantAndStoresItAsMe() = runTest {
    val participant = addMeParticipant("trip", "  Sofía Ruiz ")

    assertEquals(Participant("new", "Sofía Ruiz", AvatarColor.Green), participant)
    assertEquals(listOf("trip" to participant), groups.addedParticipants)
    assertEquals(listOf(ana, luis, participant), groups.getGroup("trip")?.participants)
    assertEquals(mapOf("trip" to "new"), me.ids.value)
    assertEquals(listOf("trip" to "new"), groups.myParticipants)
  }

  @Test
  fun picksTheFirstColorNobodyHas() = runTest {
    groups.groups.value = listOf(trip.copy(participants = listOf(ana.copy(color = AvatarColor.Blue))))

    assertEquals(AvatarColor.Pink, addMeParticipant("trip", "Sofía").color)
  }

  @Test
  fun cyclesColorsOnceEveryOneIsTaken() = runTest {
    val everyone = AvatarColor.entries.mapIndexed { i, color -> Participant("p$i", "P$i", color) }
    groups.groups.value = listOf(trip.copy(participants = everyone + Participant("x", "X", AvatarColor.Pink)))

    assertEquals(AvatarColor.Blue, addMeParticipant("trip", "Sofía").color)
  }

  @Test
  fun rejectsABlankNameOrAnUnknownGroup() = runTest {
    assertFailsWith<IllegalArgumentException> { addMeParticipant("trip", "  ") }
    assertFailsWith<IllegalArgumentException> { addMeParticipant("nope", "Sofía") }
    assertTrue(groups.addedParticipants.isEmpty())
    assertTrue(me.ids.value.isEmpty())
  }
}
