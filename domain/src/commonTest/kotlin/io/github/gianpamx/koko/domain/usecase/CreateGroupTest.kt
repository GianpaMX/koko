package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.FakeMeParticipantRepository
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CreateGroupTest {
  private val repository = FakeGroupRepository()
  private val me = FakeMeParticipantRepository()
  private var nextParticipantId = 0
  // Separate generators, as groups and participants are separate collections.
  private val createGroup =
    CreateGroup(repository, me, IdGenerator { "group" }, IdGenerator { "participant${nextParticipantId++}" })

  private val valid = NewGroup(
    name = "  Oaxaca road trip ",
    description = " Long weekend ",
    icon = GroupIcon.Landscape,
    currency = "MXN",
    participants = listOf(
      NewParticipant(" Ana López", AvatarColor.Pink),
      NewParticipant("Luis Méndez ", AvatarColor.Blue),
    ),
    meIndex = 1,
  )

  @Test
  fun storesTheGroupTrimmedWithIdsFromEachGeneratorAndMe() = runTest {
    val group = createGroup(valid)

    val expected = Group(
      id = "group",
      name = "Oaxaca road trip",
      description = "Long weekend",
      icon = GroupIcon.Landscape,
      currency = "MXN",
      participants = listOf(
        Participant("participant0", "Ana López", AvatarColor.Pink),
        Participant("participant1", "Luis Méndez", AvatarColor.Blue),
      ),
      meParticipantId = "participant1",
    )
    assertEquals(expected, group)
    assertEquals(listOf(expected), repository.created)
    assertEquals(mapOf("group" to "participant1"), me.ids.value)
  }

  @Test
  fun rejectsABlankName() = runTest {
    assertFailsWith<IllegalArgumentException> { createGroup(valid.copy(name = "   ")) }
    assertTrue(repository.created.isEmpty())
    assertTrue(me.ids.value.isEmpty())
  }

  @Test
  fun rejectsNoParticipants() = runTest {
    assertFailsWith<IllegalArgumentException> {
      createGroup(valid.copy(participants = emptyList(), meIndex = 0))
    }
  }

  @Test
  fun rejectsAMeIndexOutsideTheParticipants() = runTest {
    assertFailsWith<IllegalArgumentException> { createGroup(valid.copy(meIndex = 2)) }
    assertFailsWith<IllegalArgumentException> { createGroup(valid.copy(meIndex = -1)) }
  }

  @Test
  fun rejectsABlankParticipantName() = runTest {
    assertFailsWith<IllegalArgumentException> {
      createGroup(valid.copy(participants = listOf(NewParticipant(" ", AvatarColor.Gray))))
    }
  }
}
