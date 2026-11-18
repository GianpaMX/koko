package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CreateGroupTest {
  private val repository = RecordingGroupRepository()
  private var nextId = 0
  private val createGroup = CreateGroup(repository, IdGenerator { "id${nextId++}" })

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
  fun storesTheGroupTrimmedWithIdsAndMe() = runTest {
    val group = createGroup(valid)

    val expected = Group(
      id = "id2",
      name = "Oaxaca road trip",
      description = "Long weekend",
      icon = GroupIcon.Landscape,
      currency = "MXN",
      participants = listOf(
        Participant("id0", "Ana López", AvatarColor.Pink),
        Participant("id1", "Luis Méndez", AvatarColor.Blue),
      ),
      meParticipantId = "id1",
    )
    assertEquals(expected, group)
    assertEquals(listOf(expected), repository.created)
  }

  @Test
  fun rejectsABlankName() = runTest {
    assertFailsWith<IllegalArgumentException> { createGroup(valid.copy(name = "   ")) }
    assertTrue(repository.created.isEmpty())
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

private class RecordingGroupRepository : GroupRepository {
  val created = mutableListOf<Group>()

  override fun observeGroupSummaries(): Flow<List<GroupSummary>> = emptyFlow()

  override suspend fun createGroup(group: Group) {
    created += group
  }
}
