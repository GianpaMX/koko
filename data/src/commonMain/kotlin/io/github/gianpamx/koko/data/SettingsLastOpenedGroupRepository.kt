package io.github.gianpamx.koko.data

import com.russhwolf.settings.Settings
import io.github.gianpamx.koko.domain.repository.LastOpenedGroupRepository

/**
 * Keeps the open group's id in [settings] (SharedPreferences, NSUserDefaults, java.util.prefs,
 * localStorage), so the app reopens it after a restart.
 */
class SettingsLastOpenedGroupRepository(private val settings: Settings) : LastOpenedGroupRepository {
  override fun get(): String? = settings.getStringOrNull(Key)?.ifBlank { null }

  override suspend fun set(groupId: String?) {
    if (groupId == null) settings.remove(Key) else settings.putString(Key, groupId)
  }

  private companion object {
    const val Key = "koko.lastGroup"
  }
}
