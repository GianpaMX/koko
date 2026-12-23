package io.github.gianpamx.koko.di

import io.github.gianpamx.koko.crashreports.CrashReporter
import io.github.gianpamx.koko.crashreports.platformCrashReporter
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.decimalMark
import io.github.gianpamx.koko.domain.usecase.GetNumberLocale
import io.github.gianpamx.koko.balancedetails.BalanceDetailsViewModel
import io.github.gianpamx.koko.balancesreceipt.BalancesReceiptViewModel
import io.github.gianpamx.koko.editexpense.EditExpenseViewModel
import io.github.gianpamx.koko.editgroup.EditGroupViewModel
import io.github.gianpamx.koko.expensedetails.ExpenseDetailsViewModel
import io.github.gianpamx.koko.expenseform.DecimalMark
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel
import io.github.gianpamx.koko.groups.GroupsViewModel
import io.github.gianpamx.koko.groupreceipt.GroupReceiptViewModel
import io.github.gianpamx.koko.history.HistoryViewModel
import io.github.gianpamx.koko.joingroup.JoinGroupViewModel
import io.github.gianpamx.koko.newexpense.NewExpenseViewModel
import io.github.gianpamx.koko.newgroup.NewGroupViewModel
import io.github.gianpamx.koko.settings.SettingsViewModel
import io.github.gianpamx.koko.signin.SignInViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Compose app's object graph: data and domain bindings plus UI-only pieces and ViewModels. */
val appModule = module {
  includes(dataModule, domainModule)
  single { CurrencyRepository() }
  single<CrashReporter> { platformCrashReporter() }
  factory<DecimalMark> { val numberLocale = get<GetNumberLocale>(); DecimalMark { decimalMark(numberLocale().tag) } }
  viewModelOf(::SignInViewModel)
  viewModelOf(::SettingsViewModel)
  viewModelOf(::GroupsViewModel)
  viewModelOf(::NewGroupViewModel)
  // Their groupId comes from parametersOf in GroupDetailScreen, NewExpenseScreen, EditGroupScreen,
  // HistoryScreen, GroupReceiptScreen and BalancesReceiptScreen.
  viewModelOf(::GroupDetailViewModel)
  viewModelOf(::NewExpenseViewModel)
  viewModelOf(::EditGroupViewModel)
  viewModelOf(::HistoryViewModel)
  viewModelOf(::GroupReceiptViewModel)
  viewModelOf(::BalancesReceiptViewModel)
  // Its groupId and inviteToken come from parametersOf in JoinGroupScreen, by position.
  viewModel { (groupId: String, inviteToken: String) -> JoinGroupViewModel(groupId, inviteToken, get(), get()) }
  // Likewise for BalanceDetailsScreen's groupId and participantId.
  viewModel { (groupId: String, participantId: String) ->
    BalanceDetailsViewModel(groupId, participantId, get(), get(), get())
  }
  // Their groupId and expenseId come from parametersOf in ExpenseDetailsScreen and EditExpenseScreen.
  // Both are Strings, so they are taken by position here rather than by type as viewModelOf would.
  viewModel { (groupId: String, expenseId: String) ->
    ExpenseDetailsViewModel(groupId, expenseId, get(), get(), get(), get(), get(), get())
  }
  viewModel { (groupId: String, expenseId: String) ->
    EditExpenseViewModel(groupId, expenseId, get(), get(), get(), get(), get(), get())
  }
}
