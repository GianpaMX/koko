package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.IdGenerator
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Random UUIDs, so ids stay unique once groups are stored or synced. */
class UuidIdGenerator : IdGenerator {
  @OptIn(ExperimentalUuidApi::class)
  override fun newId(): String = Uuid.random().toString()
}
