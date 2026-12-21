package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeMeParticipantRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IsGroupListedTest {
  private val me = FakeMeParticipantRepository(mapOf("trip" to "ana"))
  private val isGroupListed = IsGroupListed(me)

  @Test
  fun aGroupWithAMeIsListed() = runTest {
    assertTrue(isGroupListed("trip"))
  }

  @Test
  fun aGroupWithoutOneIsNot() = runTest {
    assertFalse(isGroupListed("flat"))
  }

  @Test
  fun aGroupLeftHereIsNotListedAnyMore() = runTest {
    me.deleteMeParticipantId("trip")

    assertFalse(isGroupListed("trip"))
  }
}
