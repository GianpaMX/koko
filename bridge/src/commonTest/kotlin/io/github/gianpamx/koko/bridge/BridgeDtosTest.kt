package io.github.gianpamx.koko.bridge

import io.github.gianpamx.koko.domain.entity.ActivityChange
import io.github.gianpamx.koko.domain.entity.ActivityChangeKind
import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Balance
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.entity.money
import io.github.gianpamx.koko.domain.usecase.BalanceDetails
import io.github.gianpamx.koko.domain.usecase.GroupBalances
import io.github.gianpamx.koko.domain.usecase.GroupReceipt
import io.github.gianpamx.koko.domain.usecase.SettleUpItem
import io.github.gianpamx.koko.domain.usecase.BalanceExpense
import io.github.gianpamx.koko.domain.usecase.BalancePayment
import io.github.gianpamx.koko.domain.usecase.DraftPayer
import io.github.gianpamx.koko.domain.usecase.EditedParticipant
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import io.github.gianpamx.koko.domain.usecase.ExpenseDraft
import io.github.gianpamx.koko.domain.usecase.GroupEdit
import io.github.gianpamx.koko.domain.usecase.GroupHistory
import io.github.gianpamx.koko.domain.usecase.HistoryItem
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** The JSON here is what `reactApp/src/types.ts` describes: change both together. */
class BridgeDtosTest {
  private val group = Group(
    id = "oaxaca",
    name = "Oaxaca",
    description = "",
    icon = GroupIcon.Landscape,
    currency = "MXN",
    participants = listOf(Participant("ana", "Ana López", AvatarColor.Pink)),
    meParticipantId = null,
  )
  private val expense = Expense(
    id = "mezcal",
    groupId = "oaxaca",
    name = "Mezcal",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer("ana", 99_999_999_999_999)),
    beneficiaryIds = listOf("ana"),
    syncStatus = SyncStatus.Pending,
  )

  @Test
  fun expenseDetailsSurviveTheRoundTrip() {
    val dto = ExpenseDetails(group, expense).toDto()
    assertEquals(dto, Json.decodeFromString<ExpenseDetailsDto>(Json.encodeToString(dto)))
  }

  @Test
  fun writesWhatReactReads() {
    val json = Json.encodeToJsonElement(ExpenseDetailsDto.serializer(), ExpenseDetails(group, expense).toDto()).jsonObject
    val written = json.getValue("expense").jsonObject

    assertEquals("2024-11-08", written.getValue("date").jsonPrimitive.content)
    assertEquals("Drinks", written.getValue("icon").jsonPrimitive.content)
    assertEquals("Pending", written.getValue("syncStatus").jsonPrimitive.content)
    assertEquals("99999999999999", written.getValue("total").jsonObject.getValue("minorUnits").jsonPrimitive.content)
    val participant = json.getValue("group").jsonObject.getValue("participants").jsonArray.single().jsonObject
    assertEquals("AL", participant.getValue("initials").jsonPrimitive.content)
  }

  @Test
  fun anExpenseIsWrittenInItsGroupsCurrency() {
    val written = ExpenseDetails(group.copy(currency = "USD"), expense).toDto().expense

    assertEquals(MoneyDto(99_999_999_999_999, "USD"), written.total)
    assertEquals(listOf(PayerDto("ana", MoneyDto(99_999_999_999_999, "USD"))), written.payers)
  }

  @Test
  fun writesBalanceDetails() {
    val details = BalanceDetails(
      group = group,
      participant = group.participants.single(),
      balance = Balance("ana", Money(900, "MXN"), Money(300, "MXN"), Money(100, "MXN")),
      paid = listOf(BalanceExpense(expense, Money(900, "MXN"))),
      shares = listOf(BalanceExpense(expense, Money(300, "MXN"))),
      payments = listOf(BalancePayment("s1", "luis", Money(-500, "MXN"))),
      syncStatus = SyncStatus.Pending,
    )
    val dto = details.toDto()
    assertEquals(dto, Json.decodeFromString<BalanceDetailsDto>(Json.encodeToString(dto)))

    val json = Json.encodeToJsonElement(BalanceDetailsDto.serializer(), dto).jsonObject
    assertEquals(
      """{"settlementId":"s1","otherId":"luis","amount":{"minorUnits":-500,"currency":"MXN"}}""",
      json.getValue("payments").jsonArray.single().toString(),
    )
    assertEquals("-500", json.getValue("settled").jsonObject.getValue("minorUnits").jsonPrimitive.content)
    assertEquals("Pending", json.getValue("syncStatus").jsonPrimitive.content)
  }

  @Test
  fun writesTheGroupBalances() {
    val balances = GroupBalances(
      group = group,
      balances = listOf(Balance("ana", Money(900, "MXN"), Money(300, "MXN"), Money(600, "MXN"))),
      settleUp = listOf(SettleUpItem("luis", "ana", Money(600, "MXN"), settlementId = "s1")),
      total = Money(900, "MXN"),
      syncStatus = SyncStatus.Pending,
    )
    val dto = balances.toDto()
    assertEquals(dto, Json.decodeFromString<GroupBalancesDto>(Json.encodeToString(dto)))

    val json = Json.encodeToJsonElement(GroupBalancesDto.serializer(), dto).jsonObject
    assertEquals("""{"minorUnits":900,"currency":"MXN"}""", json.getValue("total").toString())
    assertEquals("Pending", json.getValue("syncStatus").jsonPrimitive.content)
  }

  @Test
  fun writesTheGroupReceipt() {
    val receipt = GroupReceipt(group, listOf(expense), group.money(expense.total), SyncStatus.Pending)
    val dto = receipt.toDto()
    assertEquals(dto, Json.decodeFromString<GroupReceiptDto>(Json.encodeToString(dto)))

    val json = Json.encodeToJsonElement(GroupReceiptDto.serializer(), dto).jsonObject
    assertEquals(1, json.getValue("expenses").jsonArray.size)
    assertEquals("Pending", json.getValue("syncStatus").jsonPrimitive.content)
  }

  @Test
  fun writesHistory() {
    val event = ActivityEvent(
      ActivityType.ExpenseChanged, "mezcal", "Mezcal",
      changes = listOf(
        ActivityChange(ActivityChangeKind.Total, fromAmount = Money(900, "MXN"), toAmount = Money(950, "MXN")),
      ),
    )
    val entry = ActivityEntry("e", "uid", "ana", event, Instant.fromEpochMilliseconds(1_731_148_920_123), recordedAt = null)
    val item = HistoryItem(entry, group.participants.single(), hasExpense = true)

    assertEquals(
      """{"items":[{"id":"e","actor":{"id":"ana","name":"Ana López","color":"Pink","initials":"AL"},""" +
        """"type":"ExpenseChanged","expenseId":"mezcal","hasExpense":true,"name":"Mezcal","amount":null,""" +
        """"from":null,"to":null,"changes":[{"kind":"Total","person":null,"from":null,"to":null,""" +
        """"fromAmount":{"minorUnits":900,"currency":"MXN"},"toAmount":{"minorUnits":950,"currency":"MXN"}}],""" +
        """"at":1731148920123,"recordedAt":null}],"hasMore":true,"isUpToDate":true,"isLate":false,"isOlderThanHistory":false}""",
      Json.encodeToString(GroupHistory(listOf(item), hasMore = true, isUpToDate = true).toDto()),
    )
  }

  @Test
  fun readsAnExpenseDraftFromReact() {
    val input = Json.decodeFromString<ExpenseDraftInput>(
      """{"groupId":"oaxaca","name":"Mezcal","icon":"Drinks","date":"2024-11-08",
        "payers":[{"participantId":"ana","minorUnits":1050}],"beneficiaryIds":["ana"]}""",
    )
    assertEquals(
      ExpenseDraft("oaxaca", "Mezcal", ExpenseIcon.Drinks, LocalDate(2024, 11, 8), listOf(DraftPayer("ana", 1050)), setOf("ana")),
      input.toDomain(),
    )
  }

  @Test
  fun readsAGroupEditFromReact() {
    val input = Json.decodeFromString<GroupEditInput>(
      """{"id":"oaxaca","name":"Oaxaca","description":"","icon":"Landscape","currency":"MXN",
        "participants":[{"id":"ana","name":"Ana","color":"Pink"},{"id":null,"name":"Luis","color":"Blue"}],"meIndex":0}""",
    )
    assertEquals(
      GroupEdit(
        "oaxaca", "Oaxaca", "", GroupIcon.Landscape, "MXN",
        listOf(EditedParticipant("ana", "Ana", AvatarColor.Pink), EditedParticipant(null, "Luis", AvatarColor.Blue)),
        0,
      ),
      input.toDomain(),
    )
  }
}
