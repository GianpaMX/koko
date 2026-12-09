package io.github.gianpamx.koko.di

import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.DefaultAppDispatchers
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.data.FirebaseAuthRepository
import io.github.gianpamx.koko.data.FirestoreIdGenerator
import io.github.gianpamx.koko.data.FirestoreExpenseRepository
import io.github.gianpamx.koko.data.FirestoreGroupRepository
import io.github.gianpamx.koko.data.FirestoreSettlementRepository
import io.github.gianpamx.koko.data.SettingsMeParticipantRepository
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.repository.AuthRepository
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import io.github.gianpamx.koko.domain.usecase.AddMeParticipant
import io.github.gianpamx.koko.domain.usecase.CreateExpense
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.DeleteExpense
import io.github.gianpamx.koko.domain.usecase.DeleteGroup
import io.github.gianpamx.koko.domain.usecase.DeleteSettlement
import io.github.gianpamx.koko.domain.usecase.GetExpenseForEdit
import io.github.gianpamx.koko.domain.usecase.GetGroup
import io.github.gianpamx.koko.domain.usecase.SignIn
import io.github.gianpamx.koko.domain.usecase.GetGroupMembers
import io.github.gianpamx.koko.domain.usecase.RemoveMember
import io.github.gianpamx.koko.domain.usecase.ResetInviteLink
import io.github.gianpamx.koko.domain.usecase.JoinGroup
import io.github.gianpamx.koko.domain.usecase.GetGroupBalances
import io.github.gianpamx.koko.domain.usecase.GetGroupForEdit
import io.github.gianpamx.koko.domain.usecase.GetGroupSummaries
import io.github.gianpamx.koko.domain.usecase.GetGroupExpenses
import io.github.gianpamx.koko.domain.usecase.GetGroupSummary
import io.github.gianpamx.koko.domain.usecase.RecordSettlement
import io.github.gianpamx.koko.domain.usecase.SetMeParticipant
import io.github.gianpamx.koko.domain.usecase.UpdateExpense
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import io.github.gianpamx.koko.editexpense.EditExpenseViewModel
import io.github.gianpamx.koko.firebase.linkHostOrNull
import io.github.gianpamx.koko.editgroup.EditGroupViewModel
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel
import io.github.gianpamx.koko.groups.GroupsViewModel
import io.github.gianpamx.koko.joingroup.JoinGroupViewModel
import io.github.gianpamx.koko.newexpense.NewExpenseViewModel
import io.github.gianpamx.koko.newgroup.NewGroupViewModel
import io.github.gianpamx.koko.sharing.GroupLinks
import io.github.gianpamx.koko.signin.SignInViewModel
import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** The app's object graph. `:domain` knows nothing about Koin; its classes are bound here. */
val appModule = module {
  single<AppDispatchers> { DefaultAppDispatchers }
  // The device's key-value storage, for what stays on this device (who "me" is per group).
  single<Settings> { Settings() }
  single<MeParticipantRepository> { SettingsMeParticipantRepository(get()) }
  single<Clock> { Clock.System }
  // Writes outlive the screen that started them, so saving doesn't wait for the server.
  single { FirestoreWrites(get()) }
  single<AuthRepository> { FirebaseAuthRepository() }
  single<GroupRepository> { FirestoreGroupRepository(get(), get(), get(), get()) }
  single<ExpenseRepository> { FirestoreExpenseRepository(get(), get()) }
  single<SettlementRepository> { FirestoreSettlementRepository(get(), get(), get()) }
  single { CurrencyRepository() }
  // Without firebase.properties the app fails at start-up anyway; .invalid never resolves.
  single { GroupLinks(linkHostOrNull ?: "koko.invalid") }
  // One id generator per Firestore collection, so each id is that collection's own auto-id.
  listOf(
    FirestoreCollections.Groups,
    FirestoreCollections.Participants,
    FirestoreCollections.Expenses,
    FirestoreCollections.Settlements,
  ).forEach { collection ->
    single<IdGenerator>(named(collection)) { FirestoreIdGenerator(collection) }
  }
  single<Today> { val clock = get<Clock>(); Today { clock.todayIn(TimeZone.currentSystemDefault()) } }
  factoryOf(::GetGroupSummaries)
  factory {
    CreateGroup(get(), get(), get(named(FirestoreCollections.Groups)), get(named(FirestoreCollections.Participants)))
  }
  factoryOf(::GetGroup)
  factory { CreateExpense(get(), get(), get(named(FirestoreCollections.Expenses))) }
  factoryOf(::GetExpenseForEdit)
  factoryOf(::UpdateExpense)
  factoryOf(::DeleteExpense)
  factoryOf(::GetGroupSummary)
  factoryOf(::GetGroupExpenses)
  factoryOf(::GetGroupBalances)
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
  viewModelOf(::SignInViewModel)
  viewModelOf(::GroupsViewModel)
  viewModelOf(::NewGroupViewModel)
  // Their groupId comes from parametersOf in GroupDetailScreen, NewExpenseScreen and EditGroupScreen.
  viewModelOf(::GroupDetailViewModel)
  viewModelOf(::NewExpenseViewModel)
  viewModelOf(::EditGroupViewModel)
  // Its groupId and inviteToken come from parametersOf in JoinGroupScreen, by position.
  viewModel { (groupId: String, inviteToken: String) -> JoinGroupViewModel(groupId, inviteToken, get(), get()) }
  // Its groupId and expenseId come from parametersOf in EditExpenseScreen. Both are Strings, so
  // they are taken by position here rather than by type as viewModelOf would.
  viewModel { (groupId: String, expenseId: String) ->
    EditExpenseViewModel(groupId, expenseId, get(), get(), get(), get(), get())
  }
}
