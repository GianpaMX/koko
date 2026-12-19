package io.github.gianpamx.koko.expensedetails

import io.github.gianpamx.koko.FakeActivityRepository
import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.ToLocal
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.HistoryArg
import io.github.gianpamx.koko.designsystem.component.HistoryDay
import io.github.gianpamx.koko.designsystem.component.HistoryText
import io.github.gianpamx.koko.designsystem.component.HistoryTime
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.usecase.GetExpenseDetails
import io.github.gianpamx.koko.domain.usecase.GetExpenseHistory
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_mxn
import koko.shared.generated.resources.history_this_added
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseDetailsViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val diego = Participant("diego", "Diego Paredes", AvatarColor.Orange)
  private val oaxaca =
    Group("oaxaca", "Oaxaca", "", GroupIcon.Landscape, "MXN", listOf(ana, luis, sofia, diego), ana.id)
  private val mezcal = Expense(
    id = "mezcal",
    groupId = oaxaca.id,
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer(ana.id, Money(140_000, "MXN")), Payer(sofia.id, Money(100_000, "MXN"))),
    beneficiaryIds = listOf(ana.id, luis.id, sofia.id, diego.id),
  )
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val activity = FakeActivityRepository()
  private val expenses = FakeExpenseRepository(listOf(mezcal))

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(expenseId: String = mezcal.id) = ExpenseDetailsViewModel(
    mezcal.groupId,
    expenseId,
    GetExpenseDetails(groups, expenses),
    GetExpenseHistory(groups, activity),
    CurrencyRepository(),
    Today { LocalDate(2024, 11, 9) },
    ToLocal { it.toLocalDateTime(TimeZone.UTC) },
    TestAppDispatchers(dispatcher),
  ).also { advanceUntilIdle() }

  private fun mxn(minorUnits: Long) = MoneyAmount(minorUnits, "MXN", Res.string.currency_symbol_mxn)

  @Test
  fun startsEmptyUntilLoaded() = runTest(dispatcher) {
    val viewModel = ExpenseDetailsViewModel(
      mezcal.groupId,
      mezcal.id,
      GetExpenseDetails(groups, expenses),
      GetExpenseHistory(groups, activity),
      CurrencyRepository(),
      Today { LocalDate(2024, 11, 9) },
      ToLocal { it.toLocalDateTime(TimeZone.UTC) },
      TestAppDispatchers(dispatcher),
    )

    assertNull(viewModel.state.value.details)
    assertFalse(viewModel.state.value.isNotFound)
  }

  @Test
  fun mapsExpensePayersAndEqualShares() = runTest(dispatcher) {
    val state = loaded().state.value
    val details = state.details!!

    assertEquals("Mezcal tasting", details.name)
    assertEquals(ExpenseIcon.Drinks.drawable, details.icon)
    assertEquals(LocalDate(2024, 11, 8), details.date)
    assertEquals(mxn(240_000), details.total)
    assertEquals(listOf("Ana López" to mxn(140_000), "Sofía Ruiz" to mxn(100_000)), details.payers.map { it.name to it.amount })
    assertEquals(
      listOf(
        "Ana López" to mxn(60_000),
        "Luis Méndez" to mxn(60_000),
        "Sofía Ruiz" to mxn(60_000),
        "Diego Paredes" to mxn(60_000),
      ),
      details.beneficiaries.map { it.name to it.amount },
    )
    assertEquals(4, details.beneficiaryCount)
    assertEquals(ana.toAvatar(), details.payers.first().avatar)
    assertFalse(details.isPending)
    assertFalse(state.isNotFound)
  }

  @Test
  fun keepsPendingStatusAndSplitsRemainders() = runTest(dispatcher) {
    expenses.expenses.value = listOf(
      mezcal.copy(
        payers = listOf(Payer(ana.id, Money(10_000, "MXN"))),
        beneficiaryIds = listOf(ana.id, luis.id, sofia.id),
        syncStatus = io.github.gianpamx.koko.domain.entity.SyncStatus.Pending,
      ),
    )

    val details = loaded().state.value.details!!
    assertTrue(details.isPending)
    assertEquals(listOf(3_334L, 3_333L, 3_333L), details.beneficiaries.map { it.amount.minorUnits })
  }

  @Test
  fun aMissingExpenseIsNotFound() = runTest(dispatcher) {
    val state = loaded("nope").state.value

    assertNull(state.details)
    assertTrue(state.isNotFound)
  }

  @Test
  fun leavesOutParticipantsThatHaveNotArrivedYet() = runTest(dispatcher) {
    expenses.expenses.value = listOf(
      mezcal.copy(
        payers = listOf(Payer(ana.id, Money(10_000, "MXN")), Payer("new", Money(2_000, "MXN"))),
        beneficiaryIds = listOf(ana.id, "new"),
      ),
    )

    val details = loaded().state.value.details!!
    assertEquals(listOf("Ana López" to mxn(10_000)), details.payers.map { it.name to it.amount })
    assertEquals(listOf("Ana López" to mxn(6_000)), details.beneficiaries.map { it.name to it.amount })
    assertEquals(2, details.beneficiaryCount)
  }

  @Test
  fun listsItsHistoryWithoutNamingIt() = runTest(dispatcher) {
    activity.entries.value = listOf(
      ActivityEntry(
        "a", "uid", ana.id, ActivityEvent.expenseAdded(mezcal),
        at = Instant.parse("2024-11-09T10:42:00Z"), recordedAt = null,
      ),
      ActivityEntry("b", "uid", ana.id, ActivityEvent.linkReset(), Instant.DISTANT_PAST, null),
    )

    val entry = loaded().state.value.history.single()
    assertEquals(HistoryText(Res.string.history_this_added, listOf(HistoryArg.Text("Ana López"))), entry.title)
    assertEquals(HistoryTime(HistoryDay(LocalDate(2024, 11, 9), isToday = true), LocalTime(10, 42)), entry.doneAt)
    assertTrue(entry.isPending)
    // It's already open.
    assertNull(entry.expenseId)
  }
}
