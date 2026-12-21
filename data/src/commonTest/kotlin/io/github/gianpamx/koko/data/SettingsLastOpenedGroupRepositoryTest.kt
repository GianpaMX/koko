package io.github.gianpamx.koko.data

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsLastOpenedGroupRepositoryTest {
  private val settings = MapSettings()
  private val repository = SettingsLastOpenedGroupRepository(settings)

  @Test
  fun startsWithNoGroup() {
    assertNull(repository.get())
  }

  @Test
  fun keepsTheOpenGroupAcrossRestarts() = runTest {
    repository.set("oaxaca")

    assertEquals("oaxaca", SettingsLastOpenedGroupRepository(settings).get())
  }

  @Test
  fun forgetsItWhenNoGroupIsOpen() = runTest {
    repository.set("oaxaca")
    repository.set(null)

    assertNull(SettingsLastOpenedGroupRepository(settings).get())
    assertEquals(emptySet(), settings.keys)
  }
}
