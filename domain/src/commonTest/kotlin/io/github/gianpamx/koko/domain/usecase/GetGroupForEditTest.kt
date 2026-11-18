package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetGroupForEditTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val group = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana), ana.id)
  private val repository = FakeGroupRepository(listOf(group), mapOf("trip" to setOf(ana.id)))

  @Test
  fun returnsTheGroupWithItsLockedParticipants() = runTest {
    assertEquals(EditableGroup(group, setOf(ana.id)), GetGroupForEdit(repository)("trip"))
  }

  @Test
  fun returnsNullForAnUnknownGroup() = runTest {
    assertNull(GetGroupForEdit(repository)("nope"))
  }

  @Test
  fun deleteGroupRemovesIt() = runTest {
    DeleteGroup(repository)("trip")

    assertEquals(listOf("trip"), repository.deleted)
    assertNull(GetGroupForEdit(repository)("trip"))
  }
}
