package io.github.gianpamx.koko.di

import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.DefaultAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.InMemoryExpenseRepository
import io.github.gianpamx.koko.data.InMemoryGroupRepository
import io.github.gianpamx.koko.data.UuidIdGenerator
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.DeleteGroup
import io.github.gianpamx.koko.domain.usecase.GetGroupForEdit
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import io.github.gianpamx.koko.editgroup.EditGroupViewModel
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel
import io.github.gianpamx.koko.groups.GroupsViewModel
import io.github.gianpamx.koko.newgroup.NewGroupViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The app's object graph. `:domain` knows nothing about Koin; its classes are bound here. */
val appModule = module {
  single<AppDispatchers> { DefaultAppDispatchers }
  single<GroupRepository> { InMemoryGroupRepository() }
  single<ExpenseRepository> { InMemoryExpenseRepository() }
  single { CurrencyRepository() }
  single<IdGenerator> { UuidIdGenerator() }
  factoryOf(::GetGroupSummaries)
  factoryOf(::CreateGroup)
  factoryOf(::GetGroupSummary)
  factoryOf(::GetGroupExpenses)
  factoryOf(::GetGroupForEdit)
  factoryOf(::UpdateGroup)
  factoryOf(::DeleteGroup)
  viewModelOf(::GroupsViewModel)
  viewModelOf(::NewGroupViewModel)
  // Their groupId comes from parametersOf in GroupDetailScreen and EditGroupScreen.
  viewModelOf(::GroupDetailViewModel)
  viewModelOf(::EditGroupViewModel)
}
