package io.github.gianpamx.koko.newexpense

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.usecase.CreateExpense
import io.github.gianpamx.koko.domain.usecase.GetGroup
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.expenseform.DecimalMark
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_eur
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

@OptIn(ExperimentalCoroutinesApi::class)
class NewExpenseViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  // Luis is "me", so he's the default payer although he isn't first.
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "EUR", listOf(ana, luis, sofia), luis.id)
  private val expenses = FakeExpenseRepository()
  private val today = LocalDate(2024, 11, 11)

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(
    groupId: String = trip.id,
    group: Group = trip,
    decimalMark: Char = '.',
  ): NewExpenseViewModel {
    val groups = FakeGroupRepository(listOf(group))
    return NewExpenseViewModel(
      groupId,
      GetGroup(groups),
      CreateExpense(groups, expenses, IdGenerator { "e1" }),
      CurrencyRepository(),
      Today { today },
      DecimalMark { decimalMark },
      TestAppDispatchers(dispatcher),
    ).also { advanceUntilIdle() }
  }

  private val NewExpenseViewModel.form get() = state.value.form!!
  private fun NewExpenseViewModel.payerKey(index: Int = 0) = form.payers[index].key
  private fun eur(minorUnits: Long) = MoneyAmount(minorUnits, "EUR", Res.string.currency_symbol_eur)

  @Test
  fun startsWithMeAsTheOnlyPayerEveryoneCheckedAndToday() = runTest(dispatcher) {
    val form = loaded().form

    assertEquals(listOf("luis"), form.payers.map { it.participantId })
    assertEquals("", form.payers.single().amountText)
    assertFalse(form.payers.single().removable)
    assertEquals(listOf(true, true, true), form.beneficiaries.map { it.checked })
    assertTrue(form.allChecked)
    assertEquals(3, form.checkedCount)
    assertEquals(today, form.date)
    assertEquals(ExpenseIcon.Receipt.drawable, form.selectedIcon)
    assertEquals("", form.name)
    assertEquals(eur(0), form.total)
    assertEquals("EUR", form.currencyCode)
  }

  @Test
  fun withoutAMeTheFirstParticipantPays() = runTest(dispatcher) {
    val form = loaded(group = trip.copy(meParticipantId = null)).form

    assertEquals(listOf("ana"), form.payers.map { it.participantId })
  }

  @Test
  fun anUnknownGroupIsNotFound() = runTest(dispatcher) {
    val state = loaded("nope").state.value

    assertEquals(NewExpenseViewModel.Result.NotFound, state.result)
    assertNull(state.form)
  }

  @Test
  fun totalAndSharesFollowTheAmountsLive() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onAmountChange(viewModel.payerKey(), "10")

    assertEquals(eur(1_000), viewModel.form.total)
    // 10.00 between 3: the leftover cent goes to the first.
    assertEquals(listOf(eur(334), eur(333), eur(333)), viewModel.form.beneficiaries.map { it.share })
  }

  @Test
  fun readsADecimalCommaAndKeepsItAsTyped() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onNameChange("Tacos")

    viewModel.onAmountChange(viewModel.payerKey(), "12,50")
    assertEquals("12,50", viewModel.form.payers.single().amountText)
    assertEquals(eur(1_250), viewModel.form.total)

    viewModel.onSave()
    advanceUntilIdle()
    assertEquals(Money(1_250, "EUR"), expenses.expenses.value.single().total)
  }

  @Test
  fun anUnreadableAmountIsMarkedAndBlocksSavingUntilFixed() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onNameChange("Tacos")
    viewModel.onAmountChange(viewModel.payerKey(), "10")
    viewModel.onAddPayer()
    assertFalse(viewModel.form.payers[1].isAmountInvalid) // Empty is fine.

    viewModel.onAmountChange(viewModel.payerKey(1), "12.505")
    assertEquals("12.505", viewModel.form.payers[1].amountText)
    assertTrue(viewModel.form.payers[1].isAmountInvalid)
    assertEquals(eur(1_000), viewModel.form.total)
    assertFalse(viewModel.state.value.canSave)

    viewModel.onAmountChange(viewModel.payerKey(1), "12.50")
    assertFalse(viewModel.form.payers[1].isAmountInvalid)
    assertTrue(viewModel.state.value.canSave)
  }

  @Test
  fun theNumberFormatDecidesWhatOneGroupOfThreeMeans() = runTest(dispatcher) {
    val point = loaded()
    point.onAmountChange(point.payerKey(), "1,250")
    assertEquals(eur(125_000), point.form.total)
    assertEquals("0.00", point.form.amountPlaceholder)

    val comma = loaded(decimalMark = ',')
    comma.onAmountChange(comma.payerKey(), "1,250")
    assertTrue(comma.form.payers.single().isAmountInvalid)
    assertEquals("0,00", comma.form.amountPlaceholder)
  }

  @Test
  fun addingPayersUsesWhoeverIsNotPayingAndStopsWhenEveryoneIs() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onAddPayer()
    assertEquals(listOf("luis", "ana"), viewModel.form.payers.map { it.participantId })
    assertTrue(viewModel.form.canAddPayer)

    viewModel.onAddPayer()
    assertEquals(listOf("luis", "ana", "sofia"), viewModel.form.payers.map { it.participantId })
    assertFalse(viewModel.form.canAddPayer)
    assertTrue(viewModel.form.payers.all { it.removable })
  }

  @Test
  fun aPayerCanOnlySwitchToSomeoneNotPayingElsewhere() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onAddPayer() // Ana
    val second = viewModel.payerKey(1)

    assertEquals(listOf("ana", "sofia"), viewModel.form.payers[1].choices.map { it.id })
    viewModel.onPayerChange(second, "luis") // Already paying in the first row.
    assertEquals("ana", viewModel.form.payers[1].participantId)

    viewModel.onPayerChange(second, "sofia")
    assertEquals("sofia", viewModel.form.payers[1].participantId)
    assertEquals(listOf("ana", "luis"), viewModel.form.payers[0].choices.map { it.id })
  }

  @Test
  fun removingAPayerDropsTheirAmountButTheLastOneStays() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onAmountChange(viewModel.payerKey(), "10")
    viewModel.onAddPayer()
    viewModel.onAmountChange(viewModel.payerKey(1), "5")
    assertEquals(eur(1_500), viewModel.form.total)

    viewModel.onRemovePayer(viewModel.payerKey(1))
    assertEquals(eur(1_000), viewModel.form.total)

    viewModel.onRemovePayer(viewModel.payerKey())
    assertEquals(listOf("luis"), viewModel.form.payers.map { it.participantId })
  }

  @Test
  fun uncheckingSomeoneGivesThemNoShareAndSplitsBetweenTheRest() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onAmountChange(viewModel.payerKey(), "9")

    viewModel.onBeneficiaryToggle("sofia")

    assertEquals(listOf(eur(450), eur(450), null), viewModel.form.beneficiaries.map { it.share })
    assertEquals(2, viewModel.form.checkedCount)
    assertFalse(viewModel.form.allChecked)
  }

  @Test
  fun toggleAllSelectsEveryoneOrClearsEveryone() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onToggleAll()
    assertEquals(0, viewModel.form.checkedCount)

    viewModel.onBeneficiaryToggle("ana")
    viewModel.onToggleAll()
    assertEquals(3, viewModel.form.checkedCount)
  }

  @Test
  fun canSaveNeedsANameATotalAndSomeoneToSplitWith() = runTest(dispatcher) {
    val viewModel = loaded()
    assertFalse(viewModel.state.value.canSave)

    viewModel.onNameChange("Dinner")
    assertFalse(viewModel.state.value.canSave) // No total yet.

    viewModel.onAmountChange(viewModel.payerKey(), "0")
    assertFalse(viewModel.state.value.canSave)

    viewModel.onAmountChange(viewModel.payerKey(), "30")
    assertTrue(viewModel.state.value.canSave)

    viewModel.onToggleAll() // Nobody checked.
    assertFalse(viewModel.state.value.canSave)
    viewModel.onToggleAll()

    viewModel.onNameChange("   ")
    assertFalse(viewModel.state.value.canSave)
  }

  @Test
  fun savingStoresTheExpenseWithoutEmptyPayers() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onIconSelect(ExpenseIcon.Drinks.name)
    viewModel.onNameChange(" Mezcal ")
    viewModel.onDateSelect(LocalDate(2024, 11, 8))
    viewModel.onAmountChange(viewModel.payerKey(), "14")
    viewModel.onAddPayer() // Ana, left empty.
    viewModel.onAddPayer()
    viewModel.onAmountChange(viewModel.payerKey(2), "10.50") // Sofía.
    viewModel.onBeneficiaryToggle("luis")

    viewModel.onSave()
    assertFalse(viewModel.state.value.canSave) // No double saves while it's stored.
    advanceUntilIdle()

    assertEquals(
      listOf(
        Expense(
          id = "e1",
          groupId = "trip",
          name = "Mezcal",
          icon = ExpenseIcon.Drinks,
          date = LocalDate(2024, 11, 8),
          payers = listOf(Payer("luis", Money(1_400, "EUR")), Payer("sofia", Money(1_050, "EUR"))),
          beneficiaryIds = listOf("ana", "sofia"),
        ),
      ),
      expenses.expenses.value,
    )
    assertEquals(NewExpenseViewModel.Result.Saved, viewModel.state.value.result)
  }

  @Test
  fun doesNotSaveAnIncompleteExpense() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onSave()
    advanceUntilIdle()

    assertTrue(expenses.expenses.value.isEmpty())
    assertNull(viewModel.state.value.result)
  }
}
