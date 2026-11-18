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

class GetGroupTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana), ana.id)
  private val getGroup = GetGroup(FakeGroupRepository(listOf(trip)))

  @Test
  fun returnsTheGroup() = runTest {
    assertEquals(trip, getGroup("trip"))
  }

  @Test
  fun returnsNullForAnUnknownGroup() = runTest {
    assertNull(getGroup("nope"))
  }
}
