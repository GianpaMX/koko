package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.LastOpenedGroupRepository

/** The group to reopen at launch, if the app was left on one. Synchronous: the first screen needs it. */
class GetLastOpenedGroup(private val repository: LastOpenedGroupRepository) {
  operator fun invoke(): String? = repository.get()
}
