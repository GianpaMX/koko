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

class SetMeParticipantTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  // Shared from another device: this one hasn't said who it is yet.
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis), meParticipantId = null)
  private val me = FakeMeParticipantRepository()
  private val setMeParticipant = SetMeParticipant(FakeGroupRepository(listOf(trip)), me)

  @Test
  fun storesWhoMeIsInTheGroup() = runTest {
    setMeParticipant("trip", luis.id)

    assertEquals(mapOf("trip" to luis.id), me.ids.value)
  }

  @Test
  fun rejectsAnUnknownGroupOrSomeoneOutsideIt() = runTest {
    assertFailsWith<IllegalArgumentException> { setMeParticipant("nope", ana.id) }
    assertFailsWith<IllegalArgumentException> { setMeParticipant("trip", "stranger") }
    assertTrue(me.ids.value.isEmpty())
  }
}
