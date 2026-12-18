package io.github.gianpamx.koko.data

import com.russhwolf.settings.Settings
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Keeps who "me" is per group in [settings], the device's key-value storage (SharedPreferences,
 * NSUserDefaults, java.util.prefs, localStorage), so it survives restarts. Keys are prefixed, since
 * on desktop and web that storage is shared with other apps or pages.
 */
class SettingsMeParticipantRepository(private val settings: Settings) : MeParticipantRepository {
  // Not every platform's Settings is observable, so this mirrors what's stored.
  private val ids = MutableStateFlow(
    settings.keys.filter { it.startsWith(KeyPrefix) }.associate { key ->
      key.removePrefix(KeyPrefix) to settings.getString(key, "")
    },
  )

  override fun observeMeParticipantIds(): Flow<Map<String, String>> = ids

  override suspend fun getMeParticipantId(groupId: String): String? = ids.value[groupId]

  override suspend fun setMeParticipantId(groupId: String, participantId: String) {
    settings.putString(KeyPrefix + groupId, participantId)
    ids.update { it + (groupId to participantId) }
  }

  override suspend fun deleteMeParticipantId(groupId: String) {
    settings.remove(KeyPrefix + groupId)
    ids.update { it - groupId }
  }

  private companion object {
    const val KeyPrefix = "koko.me."
  }
}
