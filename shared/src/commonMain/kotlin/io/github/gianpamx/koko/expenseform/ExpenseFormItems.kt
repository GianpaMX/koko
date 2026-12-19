package io.github.gianpamx.koko.expenseform

import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Everything the expense form draws, already mapped to UI types. */
data class ExpenseFormState(
  val icons: List<ExpenseIconOption>,
  val selectedIcon: DrawableResource,
  val name: String,
  val date: LocalDate,
  val currencyCode: String,
  /** Null for a currency the app doesn't know; the code is shown instead. */
  val currencySymbol: StringResource?,
  val total: MoneyAmount,
  /** What an empty amount field shows: zero, as the number format writes it. */
  val amountPlaceholder: String,
  val payers: List<PayerItem>,
  /** Someone in the group isn't paying yet. */
  val canAddPayer: Boolean,
  /** Every participant, in the group's order. */
  val beneficiaries: List<BeneficiaryItem>,
  val allChecked: Boolean,
  val checkedCount: Int,
)

/** The expense form's events, so the screens can pass them on as one value. */
data class ExpenseFormCallbacks(
  val onIconSelect: (key: String) -> Unit = {},
  val onNameChange: (String) -> Unit = {},
  val onDateSelect: (LocalDate) -> Unit = {},
  val onPayerChange: (key: Int, participantId: String) -> Unit = { _, _ -> },
  val onAmountChange: (key: Int, text: String) -> Unit = { _, _ -> },
  val onAddPayer: () -> Unit = {},
  val onRemovePayer: (key: Int) -> Unit = {},
  val onBeneficiaryToggle: (participantId: String) -> Unit = {},
  val onToggleAll: () -> Unit = {},
)

/** One entry of the icon menu. [key] identifies it when it's picked. */
data class ExpenseIconOption(
  val key: String,
  val drawable: DrawableResource,
  val label: StringResource,
  val selected: Boolean,
)

/**
 * A "Paid by" row. [key] is local to the form. [choices] are the participants this row can switch
 * to: everyone not already paying in another row, plus its own payer.
 */
data class PayerItem(
  val key: Int,
  val participantId: String,
  val name: String,
  val avatar: Avatar,
  val amountText: String,
  val choices: List<ParticipantChoice>,
  /** False for the only payer: an expense always has one. */
  val removable: Boolean,
  /** Something is typed, but it can't be read as an amount. */
  val isAmountInvalid: Boolean = false,
)

data class ParticipantChoice(val id: String, val name: String, val avatar: Avatar)

/** A "For whom" row. [share] is null when unchecked. */
data class BeneficiaryItem(
  val id: String,
  val name: String,
  val avatar: Avatar,
  val checked: Boolean,
  val share: MoneyAmount?,
)
