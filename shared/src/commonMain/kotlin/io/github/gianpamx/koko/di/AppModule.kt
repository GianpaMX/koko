package io.github.gianpamx.koko.di

import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.DefaultAppDispatchers
import io.github.gianpamx.koko.data.InMemoryGroupRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.groups.GroupsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The app's object graph. `:domain` knows nothing about Koin; its classes are bound here. */
val appModule = module {
  single<AppDispatchers> { DefaultAppDispatchers }
  single<GroupRepository> { InMemoryGroupRepository() }
  factoryOf(::GetGroupSummaries)
  viewModelOf(::GroupsViewModel)
}
