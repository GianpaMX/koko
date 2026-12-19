package io.github.gianpamx.koko.editexpense

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.usecase.DeleteExpense
import io.github.gianpamx.koko.domain.usecase.GetExpenseForEdit
import io.github.gianpamx.koko.domain.usecase.UpdateExpense
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.expenseform.DecimalMark
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.currency_symbol_mxn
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
class EditExpenseViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val diego = Participant("diego", "Diego Paredes", AvatarColor.Orange)
  private val oaxaca =
    Group("oaxaca", "Oaxaca", "", GroupIcon.Landscape, "MXN", listOf(ana, luis, sofia, diego), ana.id)
  // design/EditExpense.dc.html
  private val mezcal = Expense(
    id = "mezcal",
    groupId = oaxaca.id,
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer(ana.id, Money(140_000, "MXN")), Payer(sofia.id, Money(100_000, "MXN"))),
    beneficiaryIds = listOf(ana.id, luis.id, sofia.id, diego.id),
  )
  private val gas = mezcal.copy(id = "gas", name = "Gas", payers = listOf(Payer(luis.id, Money(120_000, "MXN"))))
  private val groups = FakeGroupRepository(listOf(oaxaca))
  private val expenses = FakeExpenseRepository(listOf(mezcal, gas))

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun TestScope.loaded(expenseId: String = mezcal.id, decimalMark: Char = '.') = EditExpenseViewModel(
    mezcal.groupId,
    expenseId,
    GetExpenseForEdit(groups, expenses),
    UpdateExpense(groups, expenses),
    DeleteExpense(expenses),
    CurrencyRepository(),
    DecimalMark { decimalMark },
    TestAppDispatchers(dispatcher),
  ).also { advanceUntilIdle() }

  private val EditExpenseViewModel.form get() = state.value.form!!
  private fun mxn(minorUnits: Long) = MoneyAmount(minorUnits, "MXN", Res.string.currency_symbol_mxn)

  @Test
  fun startsEmptyUntilLoaded() = runTest(dispatcher) {
    val viewModel = EditExpenseViewModel(
      mezcal.groupId,
      mezcal.id,
      GetExpenseForEdit(groups, expenses),
      UpdateExpense(groups, expenses),
      DeleteExpense(expenses),
      CurrencyRepository(),
      DecimalMark { '.' },
      TestAppDispatchers(dispatcher),
    )

    assertNull(viewModel.state.value.form)
    assertFalse(viewModel.state.value.canSave)
  }

  @Test
  fun prefillsTheExpenseAsInTheDesign() = runTest(dispatcher) {
    val viewModel = loaded()
    val form = viewModel.form

    assertEquals("Mezcal tasting", form.name)
    assertEquals(ExpenseIcon.Drinks.drawable, form.selectedIcon)
    assertEquals(LocalDate(2024, 11, 8), form.date)
    assertEquals(listOf("ana" to "1400.00", "sofia" to "1000.00"), form.payers.map { it.participantId to it.amountText })
    assertTrue(form.payers.all { it.removable })
    assertEquals(mxn(240_000), form.total)
    assertTrue(form.allChecked)
    assertEquals(List(4) { mxn(60_000) }, form.beneficiaries.map { it.share })
    assertEquals("Mezcal tasting", viewModel.state.value.expenseName)
    assertTrue(viewModel.state.value.canSave)
  }

  @Test
  fun fillsAmountsInTheNumberFormat() = runTest(dispatcher) {
    val viewModel = loaded(decimalMark = ',')

    assertEquals(listOf("1400,00", "1000,00"), viewModel.form.payers.map { it.amountText })
    assertEquals(mxn(240_000), viewModel.form.total)
  }

  @Test
  fun aMissingExpenseIsNotFound() = runTest(dispatcher) {
    val state = loaded("nope").state.value

    assertEquals(EditExpenseViewModel.Result.NotFound, state.result)
    assertNull(state.form)
  }

  @Test
  fun savingStoresTheChangesUnderTheSameId() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onNameChange("Mezcal and snacks")
    viewModel.onAmountChange(viewModel.form.payers[1].key, "1200")
    viewModel.onBeneficiaryToggle(diego.id)

    viewModel.onSave()
    advanceUntilIdle()

    val expected = mezcal.copy(
      name = "Mezcal and snacks",
      payers = listOf(Payer(ana.id, Money(140_000, "MXN")), Payer(sofia.id, Money(120_000, "MXN"))),
      beneficiaryIds = listOf(ana.id, luis.id, sofia.id),
    )
    assertEquals(listOf(expected, gas), expenses.expenses.value)
    assertEquals(EditExpenseViewModel.Result.Saved, viewModel.state.value.result)
  }

  @Test
  fun cannotSaveWhatANewExpenseCouldNotHave() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onNameChange(" ")
    assertFalse(viewModel.state.value.canSave)
    viewModel.onNameChange("Mezcal")

    viewModel.onToggleAll() // Clears everyone.
    assertFalse(viewModel.state.value.canSave)
    viewModel.onToggleAll()

    viewModel.form.payers.forEach { viewModel.onAmountChange(it.key, "") }
    assertFalse(viewModel.state.value.canSave)
  }

  @Test
  fun deletingAsksFirstAndDismissingKeepsIt() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onDeleteClick()
    assertTrue(viewModel.state.value.isDeleteDialogVisible)
    viewModel.onDeleteDismiss()
    advanceUntilIdle()

    assertFalse(viewModel.state.value.isDeleteDialogVisible)
    assertEquals(listOf(mezcal, gas), expenses.expenses.value)
    assertNull(viewModel.state.value.result)
  }

  @Test
  fun confirmingDeletesOnlyThisExpense() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onDeleteClick()
    viewModel.onDeleteConfirm()
    assertFalse(viewModel.state.value.canSave) // Nothing else while it's deleted.
    advanceUntilIdle()

    assertEquals(listOf(gas), expenses.expenses.value)
    assertEquals(EditExpenseViewModel.Result.Deleted, viewModel.state.value.result)
  }

  @Test
  fun confirmingWithoutTheDialogDoesNothing() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onDeleteConfirm()
    advanceUntilIdle()

    assertEquals(listOf(mezcal, gas), expenses.expenses.value)
  }
}
