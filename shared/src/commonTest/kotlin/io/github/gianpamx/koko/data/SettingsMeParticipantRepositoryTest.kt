package io.github.gianpamx.koko.data

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsMeParticipantRepositoryTest {
  private val settings = MapSettings()
  private val repository = SettingsMeParticipantRepository(settings)

  @Test
  fun storesWhoMeIsPerGroup() = runTest {
    repository.setMeParticipantId("oaxaca", "ana")
    repository.setMeParticipantId("flat", "luis")
    repository.setMeParticipantId("oaxaca", "sofia")

    assertEquals("sofia", repository.getMeParticipantId("oaxaca"))
    assertEquals(mapOf("oaxaca" to "sofia", "flat" to "luis"), repository.observeMeParticipantIds().first())
  }

  @Test
  fun deletingForgetsOnlyThatGroup() = runTest {
    repository.setMeParticipantId("oaxaca", "ana")
    repository.setMeParticipantId("flat", "luis")

    repository.deleteMeParticipantId("oaxaca")

    assertNull(repository.getMeParticipantId("oaxaca"))
    assertEquals(mapOf("flat" to "luis"), repository.observeMeParticipantIds().first())
    assertEquals(setOf("koko.me.flat"), settings.keys)
  }

  @Test
  fun survivesARestart() = runTest {
    repository.setMeParticipantId("oaxaca", "ana")

    val restarted = SettingsMeParticipantRepository(settings)

    assertEquals("ana", restarted.getMeParticipantId("oaxaca"))
    assertEquals(mapOf("oaxaca" to "ana"), restarted.observeMeParticipantIds().first())
  }

  @Test
  fun ignoresOtherKeysInTheSameStorage() = runTest {
    settings.putString("theme", "dark")

    assertEquals(emptyMap(), SettingsMeParticipantRepository(settings).observeMeParticipantIds().first())
  }
}
