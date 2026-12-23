package io.github.gianpamx.koko.di

import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.domain.usecase.AddMeParticipant
import io.github.gianpamx.koko.domain.usecase.CreateExpense
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.DeleteExpense
import io.github.gianpamx.koko.domain.usecase.DeleteGroup
import io.github.gianpamx.koko.domain.usecase.DeleteSettlement
import io.github.gianpamx.koko.domain.usecase.GetBalanceDetails
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.GetExpenseDetails
import io.github.gianpamx.koko.domain.usecase.GetExpenseForEdit
import io.github.gianpamx.koko.domain.usecase.GetExpenseHistory
import io.github.gianpamx.koko.domain.usecase.GetGroup
import io.github.gianpamx.koko.domain.usecase.GetGroupBalances
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupForEdit
import io.github.gianpamx.koko.domain.usecase.GetGroupHistory
import io.github.gianpamx.koko.domain.usecase.GetGroupMembers
import io.github.gianpamx.koko.domain.usecase.GetGroupReceipt
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.domain.usecase.GetLastOpenedGroup
import io.github.gianpamx.koko.domain.usecase.GetCrashReportsEnabled
import io.github.gianpamx.koko.domain.usecase.GetNumberLocale
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.IsGroupListed
import io.github.gianpamx.koko.domain.usecase.JoinGroup
import io.github.gianpamx.koko.domain.usecase.ObserveNumberLocale
import io.github.gianpamx.koko.domain.usecase.ObserveThemePreference
import io.github.gianpamx.koko.domain.usecase.RecordSettlement
import io.github.gianpamx.koko.domain.usecase.RemoveMember
import io.github.gianpamx.koko.domain.usecase.ResetInviteLink
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetLastOpenedGroup
import io.github.gianpamx.koko.domain.usecase.SetMeParticipant
import io.github.gianpamx.koko.domain.usecase.SetCrashReportsEnabled
import io.github.gianpamx.koko.domain.usecase.SetNumberLocale
import io.github.gianpamx.koko.domain.usecase.SetThemePreference
import io.github.gianpamx.koko.domain.usecase.SignIn
import io.github.gianpamx.koko.domain.usecase.UpdateExpense
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import org.koin.core.module.dsl.factoryOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * The app's use-case bindings. `:domain` itself knows nothing about Koin; its classes are bound
 * here against the repositories and ID generators from [dataModule].
 */
val domainModule = module {
  factoryOf(::GetDefaultCurrency)
  factoryOf(::GetLastOpenedGroup)
  factoryOf(::IsGroupListed)
  factoryOf(::SetLastOpenedGroup)
  factoryOf(::SetDefaultCurrency)
  factoryOf(::GetThemePreference)
  factoryOf(::GetNumberLocale)
  factoryOf(::ObserveThemePreference)
  factoryOf(::ObserveNumberLocale)
  factoryOf(::SetThemePreference)
  factoryOf(::SetNumberLocale)
  factoryOf(::GetCrashReportsEnabled)
  factoryOf(::SetCrashReportsEnabled)
  factoryOf(::GetGroupSummaries)
  factory {
    CreateGroup(get(), get(), get(named(FirestoreCollections.Groups)), get(named(FirestoreCollections.Participants)))
  }
  factoryOf(::GetGroup)
  factory { CreateExpense(get(), get(), get(named(FirestoreCollections.Expenses))) }
  factoryOf(::GetExpenseForEdit)
  factoryOf(::GetExpenseDetails)
  factoryOf(::UpdateExpense)
  factoryOf(::DeleteExpense)
  factoryOf(::GetGroupSummary)
  factoryOf(::GetGroupExpenses)
  factoryOf(::GetGroupBalances)
  factoryOf(::GetBalanceDetails)
  factoryOf(::GetGroupReceipt)
  factoryOf(::GetGroupHistory)
  factoryOf(::GetExpenseHistory)
  factory { RecordSettlement(get(), get(), get(named(FirestoreCollections.Settlements))) }
  factoryOf(::DeleteSettlement)
  factoryOf(::SetMeParticipant)
  factory { AddMeParticipant(get(), get(), get(named(FirestoreCollections.Participants))) }
  factoryOf(::GetGroupForEdit)
  factory { UpdateGroup(get(), get(), get(), get(), get(named(FirestoreCollections.Participants))) }
  factoryOf(::DeleteGroup)
  factoryOf(::SignIn)
  factoryOf(::JoinGroup)
  factoryOf(::GetGroupMembers)
  factoryOf(::RemoveMember)
  factoryOf(::ResetInviteLink)
}
