package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.FakeMeParticipantRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InMemoryGroupRepositoryTest {
  private val me = FakeMeParticipantRepository()
  private val repository = InMemoryGroupRepository(me)

  @Test
  fun sampleGroupsKeepTheirOwnMeUntilOneIsStored() = runTest {
    assertEquals(SampleGroups, repository.observeGroups().first())
    assertEquals("ana", repository.getGroup("oaxaca")?.meParticipantId)
    // Friday padel is as if shared from another device: no "me" yet.
    assertEquals(null, repository.getGroup("padel")?.meParticipantId)
  }

  @Test
  fun aGroupWithoutMeGetsTheStoredOne() = runTest {
    me.setMeParticipantId("padel", "teo")

    assertEquals("teo", repository.getGroup("padel")?.meParticipantId)
  }

  @Test
  fun theStoredMeWins() = runTest {
    me.setMeParticipantId("oaxaca", "diego")

    assertEquals("diego", repository.getGroup("oaxaca")?.meParticipantId)
    assertEquals(
      SampleGroups.map { if (it.id == "oaxaca") it.copy(meParticipantId = "diego") else it },
      repository.observeGroups().first(),
    )
  }
}
