package io.github.gianpamx.koko.bridge

import io.github.gianpamx.koko.di.dataModule
import io.github.gianpamx.koko.di.domainModule
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.entity.formatAmountInput as formatAmountInputRule
import io.github.gianpamx.koko.domain.entity.initialsOf as initialsOfRule
import io.github.gianpamx.koko.domain.entity.parseMinorUnits as parseMinorUnitsRule
import io.github.gianpamx.koko.domain.entity.splitEqually as splitEquallyRule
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
import io.github.gianpamx.koko.domain.usecase.GetNumberLocale
import io.github.gianpamx.koko.domain.usecase.GetThemePreference
import io.github.gianpamx.koko.domain.usecase.IsGroupListed
import io.github.gianpamx.koko.domain.usecase.JoinGroup
import io.github.gianpamx.koko.domain.usecase.RecordSettlement
import io.github.gianpamx.koko.domain.usecase.RemoveMember
import io.github.gianpamx.koko.domain.usecase.ResetInviteLink
import io.github.gianpamx.koko.domain.usecase.SetDefaultCurrency
import io.github.gianpamx.koko.domain.usecase.SetLastOpenedGroup
import io.github.gianpamx.koko.domain.usecase.SetMeParticipant
import io.github.gianpamx.koko.domain.usecase.SetNumberLocale
import io.github.gianpamx.koko.domain.usecase.SetThemePreference
import io.github.gianpamx.koko.domain.usecase.SignIn
import io.github.gianpamx.koko.domain.usecase.UpdateExpense
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import io.github.gianpamx.koko.firebase.initializeFirebase
import io.github.gianpamx.koko.sharing.GroupLinks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.logger.Level
import org.koin.mp.KoinPlatform

private val json = Json {
  ignoreUnknownKeys = true
  encodeDefaults = true
}

private fun koin(): Koin = KoinPlatform.getKoin()

/** Calls [onError] if [flow] fails, which ends it: the subscriber has to start a new one. */
internal fun <T> subscribe(
  flow: Flow<T>,
  encode: (T) -> String,
  onData: (String) -> Unit,
  onError: (String) -> Unit,
): Subscription {
  val job = flow
    .onEach { onData(encode(it)) }
    .catch { error -> onError(error.message ?: error.toString()) }
    .launchIn(CoroutineScope(SupervisorJob() + Dispatchers.Default))
  return Subscription(job)
}

/**
 * Koko's use cases for a UI written outside Kotlin: the React app (through `ReactBridge.kt`'s
 * `@JsExport` functions) and the SwiftUI app (directly, from the `KokoBridge` framework). Entities
 * travel as the JSON DTOs in `BridgeDtos.kt`. Flow-backed use cases are [Subscription]s, whose
 * callbacks run on a background thread.
 */
object KokoBridge {
  /**
   * Connects Koko to Firebase and starts its object graph. Safe to call more than once.
   * Throws if `firebase.properties` wasn't configured at build time.
   */
  fun initialize() {
    initializeFirebase()
    if (KoinPlatform.getKoinOrNull() == null) {
      KoinPlatform.startKoin(listOf(dataModule, domainModule), Level.ERROR)
    }
  }

  fun isSignedIn(): Boolean = koin().get<SignIn>().isSignedIn

  /** Creates (or retrieves) this browser's anonymous account. Resolves to its uid. */
  suspend fun signIn(): String = koin().get<SignIn>().invoke()

  // ---- Suspend use cases ----

  suspend fun getGroup(groupId: String): String =
    json.encodeToString<GroupDto?>(koin().get<GetGroup>()(groupId)?.toDto())

  suspend fun getGroupForEdit(groupId: String): String =
    json.encodeToString<EditableGroupDto?>(koin().get<GetGroupForEdit>()(groupId)?.toDto())

  suspend fun getExpenseForEdit(groupId: String, expenseId: String): String =
    json.encodeToString<EditableExpenseDto?>(koin().get<GetExpenseForEdit>()(groupId, expenseId)?.toDto())

  suspend fun createGroup(inputJson: String): String {
    val input = json.decodeFromString<NewGroupInput>(inputJson)
    return json.encodeToString(koin().get<CreateGroup>()(input.toDomain()).toDto())
  }

  suspend fun updateGroup(inputJson: String): String {
    val input = json.decodeFromString<GroupEditInput>(inputJson)
    return json.encodeToString(koin().get<UpdateGroup>()(input.toDomain()).toDto())
  }

  suspend fun deleteGroup(groupId: String) {
    koin().get<DeleteGroup>()(groupId)
  }

  suspend fun createExpense(inputJson: String): String {
    val input = json.decodeFromString<ExpenseDraftInput>(inputJson)
    val expense = koin().get<CreateExpense>()(input.toDomain())
    return json.encodeToString(expense.toDto(currencyOf(expense.groupId)))
  }

  suspend fun updateExpense(groupId: String, expenseId: String, inputJson: String): String {
    val input = json.decodeFromString<ExpenseDraftInput>(inputJson)
    val expense = koin().get<UpdateExpense>()(groupId, expenseId, input.toDomain())
    return json.encodeToString(expense.toDto(currencyOf(groupId)))
  }

  suspend fun deleteExpense(groupId: String, expenseId: String) {
    koin().get<DeleteExpense>()(groupId, expenseId)
  }

  suspend fun recordSettlement(groupId: String, fromId: String, toId: String, minorUnits: Long): String =
    json.encodeToString(
      koin().get<RecordSettlement>()(groupId, fromId, toId, minorUnits).toDto(currencyOf(groupId)),
    )

  /** The currency group [groupId]'s amounts are in; they have none of their own. */
  private suspend fun currencyOf(groupId: String): String =
    requireNotNull(koin().get<GetGroup>()(groupId)) { "No group $groupId" }.currency

  suspend fun deleteSettlement(groupId: String, settlementId: String) {
    koin().get<DeleteSettlement>()(groupId, settlementId)
  }

  suspend fun setMeParticipant(groupId: String, participantId: String) {
    koin().get<SetMeParticipant>()(groupId, participantId)
  }

  suspend fun addMeParticipant(groupId: String, name: String): String =
    json.encodeToString(koin().get<AddMeParticipant>()(groupId, name).toDto())

  suspend fun joinGroup(groupId: String, inviteToken: String): String =
    json.encodeToString(koin().get<JoinGroup>()(groupId, inviteToken).toDto())

  suspend fun removeMember(groupId: String, uid: String) {
    koin().get<RemoveMember>()(groupId, uid)
  }

  suspend fun resetInviteLink(groupId: String) {
    koin().get<ResetInviteLink>()(groupId)
  }

  // ---- App settings ----

  fun getDefaultCurrency(): String = koin().get<GetDefaultCurrency>()()

  suspend fun setDefaultCurrency(code: String) {
    koin().get<SetDefaultCurrency>()(code)
  }

  /** The group that was open when the app was last left, to reopen it; null if it was on the list. */
  fun getLastOpenedGroup(): String? = koin().get<GetLastOpenedGroup>()()

  /** Remembers the open group (null: none is), for the next launch to reopen. */
  suspend fun setLastOpenedGroup(groupId: String?) {
    koin().get<SetLastOpenedGroup>()(groupId)
  }

  /** Whether this device lists the group (it has a "me" there): only a listed group is reopened. */
  suspend fun isGroupListed(groupId: String): Boolean = koin().get<IsGroupListed>()(groupId)

  fun getThemePreference(): String = koin().get<GetThemePreference>()().name

  suspend fun setThemePreference(preference: String) {
    koin().get<SetThemePreference>()(ThemePreference.valueOf(preference))
  }

  /** Every number format to choose from, as JSON. */
  fun getNumberLocales(): String =
    Json.encodeToString(NumberLocale.entries.map { NumberLocaleDto(it.name, it.tag, it.displayName) })

  fun getNumberLocale(): String = koin().get<GetNumberLocale>()().name

  suspend fun setNumberLocale(key: String) {
    koin().get<SetNumberLocale>()(NumberLocale.valueOf(key))
  }

  // ---- Rules the forms apply as the user types ----

  /** Equal shares of [minorUnits], in order; see [splitEquallyRule]. */
  fun splitEqually(minorUnits: Long, parts: Int): List<Long> = splitEquallyRule(minorUnits, parts)

  fun initialsOf(name: String): String = initialsOfRule(name)

  /** [decimalMark] is "," or ".". */
  fun parseMinorUnits(text: String, decimalMark: String): Long? =
    parseMinorUnitsRule(text, decimalMark.single())

  fun formatAmountInput(minorUnits: Long, decimalMark: String): String =
    formatAmountInputRule(minorUnits, decimalMark.single())

  // ---- Links ----

  fun buildJoinLink(groupId: String, inviteToken: String): String =
    koin().get<GroupLinks>().linkTo(groupId, inviteToken)

  /** Null if [text] has no join link; otherwise `{groupId, token}` as JSON. */
  fun inviteIn(text: String): String {
    val invite = koin().get<GroupLinks>().inviteIn(text) ?: return "null"
    return json.encodeToString(InviteDto(invite.groupId, invite.token))
  }

  // ---- Flow-backed use cases (live subscriptions) ----

  fun observeGroupSummaries(onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetGroupSummaries>().invoke(),
      { json.encodeToString(it.map { summary -> summary.toDto() }) },
      onData,
      onError,
    )

  fun observeGroupSummary(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetGroupSummary>().invoke(groupId),
      { json.encodeToString<GroupSummaryDto?>(it?.toDto()) },
      onData,
      onError,
    )

  fun observeGroupExpenses(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      // With the group's currency, which the amounts are in: from the group, as it changes.
      combine(
        koin().get<GetGroupExpenses>().invoke(groupId),
        koin().get<GetGroupSummary>().invoke(groupId).map { it?.group?.currency }.filterNotNull().distinctUntilChanged(),
      ) { expenses, currency -> expenses.map { it.toDto(currency) } },
      { json.encodeToString(it) },
      onData,
      onError,
    )

  fun observeGroupBalances(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetGroupBalances>().invoke(groupId),
      { json.encodeToString<GroupBalancesDto?>(it?.toDto()) },
      onData,
      onError,
    )

  fun observeBalanceDetails(groupId: String, participantId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetBalanceDetails>().invoke(groupId, participantId),
      { json.encodeToString<BalanceDetailsDto?>(it?.toDto()) },
      onData,
      onError,
    )

  fun observeGroupReceipt(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetGroupReceipt>().invoke(groupId),
      { json.encodeToString<GroupReceiptDto?>(it?.toDto()) },
      onData,
      onError,
    )

  fun observeExpenseDetails(groupId: String, expenseId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetExpenseDetails>().invoke(groupId, expenseId),
      { json.encodeToString<ExpenseDetailsDto?>(it?.toDto()) },
      onData,
      onError,
    )

  /** The latest [limit] entries of the group's history, newest first. */
  fun observeGroupHistory(groupId: String, limit: Int, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetGroupHistory>().invoke(groupId, limit),
      { json.encodeToString<GroupHistoryDto?>(it?.toDto()) },
      onData,
      onError,
    )

  fun observeExpenseHistory(groupId: String, expenseId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetExpenseHistory>().invoke(groupId, expenseId),
      { json.encodeToString(it.map { item -> item.toDto() }) },
      onData,
      onError,
    )

  fun observeGroupMembers(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription =
    subscribe(
      koin().get<GetGroupMembers>().invoke(groupId),
      { json.encodeToString(it.map { member -> member.toDto() }) },
      onData,
      onError,
    )
}
