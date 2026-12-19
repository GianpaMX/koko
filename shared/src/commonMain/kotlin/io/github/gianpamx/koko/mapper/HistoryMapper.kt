package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.ToLocal
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.designsystem.component.HistoryArg
import io.github.gianpamx.koko.designsystem.component.HistoryDay
import io.github.gianpamx.koko.designsystem.component.HistoryEntry
import io.github.gianpamx.koko.designsystem.component.HistoryText
import io.github.gianpamx.koko.designsystem.component.HistoryTime
import io.github.gianpamx.koko.domain.entity.ActivityChange
import io.github.gianpamx.koko.domain.entity.ActivityChangeKind
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.usecase.HistoryItem
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.history_change_currency
import koko.shared.generated.resources.history_change_date
import koko.shared.generated.resources.history_change_description
import koko.shared.generated.resources.history_change_icon
import koko.shared.generated.resources.history_change_name
import koko.shared.generated.resources.history_change_participant_added
import koko.shared.generated.resources.history_change_participant_removed
import koko.shared.generated.resources.history_change_participant_renamed
import koko.shared.generated.resources.history_change_payer
import koko.shared.generated.resources.history_change_split_added
import koko.shared.generated.resources.history_change_split_removed
import koko.shared.generated.resources.history_change_total
import koko.shared.generated.resources.history_change_unknown
import koko.shared.generated.resources.history_change_who
import koko.shared.generated.resources.history_expense_added
import koko.shared.generated.resources.history_expense_changed
import koko.shared.generated.resources.history_expense_deleted
import koko.shared.generated.resources.history_group_changed
import koko.shared.generated.resources.history_group_created
import koko.shared.generated.resources.history_identity_changed
import koko.shared.generated.resources.history_joined
import koko.shared.generated.resources.history_left
import koko.shared.generated.resources.history_link_reset
import koko.shared.generated.resources.history_member_removed
import koko.shared.generated.resources.history_member_removed_unknown
import koko.shared.generated.resources.history_nothing
import koko.shared.generated.resources.history_payment
import koko.shared.generated.resources.history_payment_recorded
import koko.shared.generated.resources.history_payment_undone
import koko.shared.generated.resources.history_someone
import koko.shared.generated.resources.history_this_added
import koko.shared.generated.resources.history_this_changed
import koko.shared.generated.resources.history_this_deleted
import koko.shared.generated.resources.history_unknown
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Apart by more than this, an entry says both when it was done and when it was synced. */
private val SyncedLater = 1.hours

/** Turns domain history items into what a history shows, as seen on [today]. */
class HistoryMapper(
  private val currencies: CurrencyRepository,
  private val toLocal: ToLocal,
  private val today: LocalDate,
) {
  /** [ofExpense] when it's listed under the expense it's about, which it then doesn't name. */
  fun toHistoryEntry(item: HistoryItem, ofExpense: Boolean = false): HistoryEntry {
    val entry = item.entry
    val recordedAt = entry.recordedAt
    return HistoryEntry(
      id = entry.id,
      avatar = item.actor?.toAvatar(),
      title = title(item, ofExpense),
      details = details(item),
      doneAt = entry.at.toHistoryTime(),
      syncedAt = recordedAt?.takeIf { (it - entry.at).absoluteValue > SyncedLater }?.toHistoryTime(),
      isPending = recordedAt == null,
      expenseId = entry.event.expenseId?.takeIf { item.hasExpense && !ofExpense },
    )
  }

  private fun title(item: HistoryItem, ofExpense: Boolean): HistoryText {
    val event = item.entry.event
    val who = person(item.actor?.name)
    val expense = listOf(who, text(event.name), amount(event.amount))
    return when (event.type) {
      ActivityType.ExpenseAdded ->
        if (ofExpense) text(Res.string.history_this_added, who) else HistoryText(Res.string.history_expense_added, expense)
      ActivityType.ExpenseChanged ->
        if (ofExpense) {
          text(Res.string.history_this_changed, who)
        } else {
          text(Res.string.history_expense_changed, who, text(event.name))
        }
      ActivityType.ExpenseDeleted ->
        if (ofExpense) {
          text(Res.string.history_this_deleted, who)
        } else {
          HistoryText(Res.string.history_expense_deleted, expense)
        }
      ActivityType.PaymentRecorded -> text(Res.string.history_payment_recorded, who)
      ActivityType.PaymentUndone -> text(Res.string.history_payment_undone, who)
      ActivityType.GroupCreated -> text(Res.string.history_group_created, who)
      ActivityType.GroupChanged -> text(Res.string.history_group_changed, who)
      ActivityType.Joined -> text(Res.string.history_joined, who)
      ActivityType.IdentityChanged -> text(Res.string.history_identity_changed, who)
      ActivityType.Left -> text(Res.string.history_left, who)
      ActivityType.MemberRemoved ->
        if (event.name == null) {
          text(Res.string.history_member_removed_unknown, who)
        } else {
          text(Res.string.history_member_removed, who, text(event.name))
        }
      ActivityType.LinkReset -> text(Res.string.history_link_reset, who)
      ActivityType.Unknown -> text(Res.string.history_unknown, who)
    }
  }

  private fun details(item: HistoryItem): List<HistoryText> {
    val event = item.entry.event
    return when (event.type) {
      ActivityType.PaymentRecorded, ActivityType.PaymentUndone ->
        listOf(text(Res.string.history_payment, person(event.from), person(event.to), amount(event.amount)))
      ActivityType.IdentityChanged ->
        listOf(text(Res.string.history_change_who, person(event.from), person(item.actor?.name)))
      else -> event.changes.map(::change)
    }
  }

  private fun change(change: ActivityChange): HistoryText {
    val from = text(change.from)
    val to = text(change.to)
    val person = person(change.person)
    return when (change.kind) {
      ActivityChangeKind.Name -> text(Res.string.history_change_name, from, to)
      ActivityChangeKind.Description -> text(Res.string.history_change_description, from, to)
      ActivityChangeKind.Icon -> text(Res.string.history_change_icon)
      ActivityChangeKind.Currency -> text(Res.string.history_change_currency, from, to)
      ActivityChangeKind.Date -> {
        val before = change.from?.let(LocalDate::parseOrNull)
        val after = change.to?.let(LocalDate::parseOrNull)
        // Dates are written without the year, so they're left as they're stored when that's what changed.
        if (before == null || after == null || before.year != after.year) {
          text(Res.string.history_change_date, from, to)
        } else {
          text(Res.string.history_change_date, HistoryArg.Date(before), HistoryArg.Date(after))
        }
      }
      ActivityChangeKind.Total ->
        text(Res.string.history_change_total, amount(change.fromAmount), amount(change.toAmount))
      ActivityChangeKind.Payer ->
        text(Res.string.history_change_payer, person, amount(change.fromAmount), amount(change.toAmount))
      ActivityChangeKind.SplitAdded -> text(Res.string.history_change_split_added, person)
      ActivityChangeKind.SplitRemoved -> text(Res.string.history_change_split_removed, person)
      ActivityChangeKind.ParticipantAdded -> text(Res.string.history_change_participant_added, person)
      ActivityChangeKind.ParticipantRemoved -> text(Res.string.history_change_participant_removed, person)
      ActivityChangeKind.ParticipantRenamed -> text(Res.string.history_change_participant_renamed, from, to)
      ActivityChangeKind.Unknown -> text(Res.string.history_change_unknown)
    }
  }

  private fun text(resource: StringResource, vararg args: HistoryArg) = HistoryText(resource, args.toList())

  private fun text(text: String?): HistoryArg =
    if (text.isNullOrEmpty()) HistoryArg.Resource(Res.string.history_nothing) else HistoryArg.Text(text)

  private fun person(name: String?): HistoryArg =
    if (name == null) HistoryArg.Resource(Res.string.history_someone) else HistoryArg.Text(name)

  private fun amount(money: Money?): HistoryArg =
    if (money == null) text(null) else HistoryArg.Amount(money.toMoneyAmount(currencies.symbolOf(money.currency)))

  private fun Instant.toHistoryTime(): HistoryTime {
    val local = toLocal(this)
    val day = HistoryDay(
      date = local.date,
      isToday = local.date == today,
      isYesterday = local.date == today.minus(1, DateTimeUnit.DAY),
    )
    return HistoryTime(day, local.time)
  }
}

private fun LocalDate.Companion.parseOrNull(text: String) = runCatching { parse(text) }.getOrNull()
