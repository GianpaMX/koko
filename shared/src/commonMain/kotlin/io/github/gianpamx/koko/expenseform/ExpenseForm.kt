package io.github.gianpamx.koko.expenseform

import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.usecase.ExpenseDraft
import io.github.gianpamx.koko.domain.usecase.DraftPayer
import io.github.gianpamx.koko.domain.entity.formatAmountInput
import io.github.gianpamx.koko.domain.entity.parseMinorUnits
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.label
import io.github.gianpamx.koko.mapper.toAvatar
import io.github.gianpamx.koko.mapper.toMoneyAmount
import kotlinx.datetime.LocalDate

/** A "Paid by" row as typed: [amountText] is parsed only to compute totals and to save. */
internal data class FormPayer(val key: Int, val participantId: String, val amountText: String = "")

/**
 * The raw expense form shared by the New expense (and later Edit expense) ViewModels.
 * [ExpenseFormState] is derived from it, so it holds only what the UI draws. Every edit returns a
 * new copy.
 */
internal data class ExpenseForm(
  val group: Group,
  val icon: ExpenseIcon = ExpenseIcon.Receipt,
  val name: String = "",
  val date: LocalDate,
  val payers: List<FormPayer>,
  val checkedIds: Set<String>,
  /** The number format's own, to read and fill in amounts. */
  val decimalMark: Char,
  val nextKey: Int = payers.maxOf { it.key } + 1,
) {
  val total: Money get() = Money(payers.sumOf { it.minorUnits }, group.currency)

  /** Has a name, only readable amounts, a total above zero and someone to split it with. */
  val isComplete: Boolean
    get() = name.isNotBlank() && payers.none { it.isInvalid } && total.minorUnits > 0 && checkedIds.isNotEmpty()

  /** What this row paid, in minor units; 0 while empty or unreadable. */
  private val FormPayer.minorUnits: Long get() = parseMinorUnits(amountText, decimalMark) ?: 0

  /** Something is typed, but it isn't an amount. */
  private val FormPayer.isInvalid: Boolean
    get() = amountText.isNotBlank() && parseMinorUnits(amountText, decimalMark) == null

  fun withIcon(key: String) = copy(icon = ExpenseIcon.valueOf(key))

  /** Adds a row for the first participant who isn't paying yet; does nothing if everyone is. */
  fun withPayerAdded(): ExpenseForm {
    val free = freeParticipants().firstOrNull() ?: return this
    return copy(payers = payers + FormPayer(nextKey, free.id), nextKey = nextKey + 1)
  }

  /** The last remaining payer stays: an expense always has one. */
  fun withoutPayer(key: Int) =
    if (payers.size <= 1) this else copy(payers = payers.filterNot { it.key == key })

  /** Switches a row to [participantId], unless they already pay in another row. */
  fun withPayer(key: Int, participantId: String): ExpenseForm {
    if (payers.any { it.key != key && it.participantId == participantId }) return this
    return updatePayer(key) { it.copy(participantId = participantId) }
  }

  /** [text] is kept as typed, even if it isn't an amount. */
  fun withAmount(key: Int, text: String) = updatePayer(key) { it.copy(amountText = text) }

  fun withToggled(participantId: String) = copy(
    checkedIds = if (participantId in checkedIds) checkedIds - participantId else checkedIds + participantId,
  )

  /** Checks everyone, or clears everyone if all are already checked. */
  fun withAllToggled() = copy(
    checkedIds = if (allChecked) emptySet() else group.participants.map { it.id }.toSet(),
  )

  fun toDraft() = ExpenseDraft(
    groupId = group.id,
    name = name,
    icon = icon,
    date = date,
    payers = payers.map { DraftPayer(it.participantId, it.minorUnits) },
    beneficiaryIds = checkedIds,
  )

  fun toState(currencies: CurrencyRepository): ExpenseFormState {
    val symbol = currencies.symbolOf(group.currency)
    val byId = group.participants.associateBy { it.id }
    val checked = group.participants.filter { it.id in checkedIds }
    val shares = if (checked.isEmpty()) emptyMap() else {
      checked.map { it.id }.zip(total.splitEqually(checked.size)).toMap()
    }
    return ExpenseFormState(
      icons = ExpenseIcon.entries.map { ExpenseIconOption(it.name, it.drawable, it.label, it == icon) },
      selectedIcon = icon.drawable,
      name = name,
      date = date,
      currencyCode = group.currency,
      currencySymbol = symbol,
      total = total.toMoneyAmount(symbol),
      amountPlaceholder = formatAmountInput(0, decimalMark),
      payers = payers.map { payer ->
        val participant = byId.getValue(payer.participantId)
        val takenElsewhere = payers.filter { it.key != payer.key }.map { it.participantId }.toSet()
        PayerItem(
          key = payer.key,
          participantId = participant.id,
          name = participant.name,
          avatar = participant.toAvatar(),
          amountText = payer.amountText,
          isAmountInvalid = payer.isInvalid,
          choices = group.participants.filterNot { it.id in takenElsewhere }.map { it.toChoice() },
          removable = payers.size > 1,
        )
      },
      canAddPayer = freeParticipants().isNotEmpty(),
      beneficiaries = group.participants.map {
        BeneficiaryItem(
          id = it.id,
          name = it.name,
          avatar = it.toAvatar(),
          checked = it.id in checkedIds,
          share = shares[it.id]?.toMoneyAmount(symbol),
        )
      },
      allChecked = allChecked,
      checkedCount = checked.size,
    )
  }

  private val allChecked: Boolean get() = group.participants.all { it.id in checkedIds }

  private fun freeParticipants(): List<Participant> {
    val paying = payers.map { it.participantId }.toSet()
    return group.participants.filterNot { it.id in paying }
  }

  private inline fun updatePayer(key: Int, transform: (FormPayer) -> FormPayer) =
    copy(payers = payers.map { if (it.key == key) transform(it) else it })

  companion object {
    /** A new expense: "me" (or, if unknown, the first participant) pays, everyone shares, dated [today]. */
    fun startingFor(group: Group, today: LocalDate, decimalMark: Char) = ExpenseForm(
      group = group,
      date = today,
      payers = listOf(
        FormPayer(
          key = 1,
          participantId = group.participants.firstOrNull { it.id == group.meParticipantId }?.id
            ?: group.participants.first().id,
        ),
      ),
      checkedIds = group.participants.map { it.id }.toSet(),
      decimalMark = decimalMark,
    )

    /** An existing [expense] of [group], to edit. */
    fun from(group: Group, expense: Expense, decimalMark: Char) = ExpenseForm(
      group = group,
      icon = expense.icon,
      name = expense.name,
      date = expense.date,
      payers = expense.payers.mapIndexed { index, payer ->
        FormPayer(index + 1, payer.participantId, formatAmountInput(payer.amount.minorUnits, decimalMark))
      },
      checkedIds = expense.beneficiaryIds.toSet(),
      decimalMark = decimalMark,
    )
  }
}

private fun Participant.toChoice() = ParticipantChoice(id, name, toAvatar())
