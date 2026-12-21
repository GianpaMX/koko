package io.github.gianpamx.koko.domain.entity

import kotlin.time.Instant

/** What someone did in a group. Stored by name: don't rename or reuse one. */
enum class ActivityType {
  ExpenseAdded,
  ExpenseChanged,
  ExpenseDeleted,
  PaymentRecorded,
  PaymentUndone,
  GroupCreated,
  GroupChanged,
  Joined,

  /** Said who they are in the group: for the first time, or someone else than before. */
  IdentityChanged,
  Left,
  MemberRemoved,
  LinkReset,

  /** Something a newer version of the app recorded. */
  Unknown,
}

/** What changed in an expense or a group. Stored by name: don't rename or reuse one. */
enum class ActivityChangeKind {
  Name,
  Description,
  Icon,
  Currency,

  /** ISO 8601 dates. */
  Date,
  Total,

  /** What [ActivityChange.person] paid. */
  Payer,
  SplitAdded,
  SplitRemoved,
  ParticipantAdded,
  ParticipantRemoved,
  ParticipantRenamed,

  /** Something a newer version of the app recorded. */
  Unknown,
}

/**
 * One thing that changed, as it was before and after: [from] and [to] for text, [fromAmount] and
 * [toAmount] for money. [person] is the name of whoever it's about.
 */
data class ActivityChange(
  val kind: ActivityChangeKind,
  val person: String? = null,
  val from: String? = null,
  val to: String? = null,
  val fromAmount: Money? = null,
  val toAmount: Money? = null,
)

/**
 * Something done in a group, to be recorded along with doing it. People are kept by the name they
 * had then, since they can be renamed or removed later; so are expenses. The functions that make
 * one say which fields each [type] uses.
 */
data class ActivityEvent(
  val type: ActivityType,
  /** The expense it's about, if any. */
  val expenseId: String? = null,
  /** The expense's, group's or removed member's name. */
  val name: String? = null,
  val amount: Money? = null,
  /** Who paid, or who they said they were before. */
  val from: String? = null,
  /** Who was paid. */
  val to: String? = null,
  val changes: List<ActivityChange> = emptyList(),
) {
  companion object {
    fun expenseAdded(group: Group, expense: Expense) =
      ActivityEvent(ActivityType.ExpenseAdded, expense.id, expense.name, group.money(expense.total))

    fun expenseDeleted(group: Group, expense: Expense) =
      ActivityEvent(ActivityType.ExpenseDeleted, expense.id, expense.name, group.money(expense.total))

    /** Null if [new] is the same as [old]. */
    fun expenseChanged(group: Group, old: Expense, new: Expense): ActivityEvent? =
      new.changesFrom(old, group).takeIf { it.isNotEmpty() }
        ?.let { ActivityEvent(ActivityType.ExpenseChanged, new.id, new.name, changes = it) }

    fun paymentRecorded(group: Group, settlement: Settlement) =
      payment(ActivityType.PaymentRecorded, group, settlement)

    fun paymentUndone(group: Group, settlement: Settlement) = payment(ActivityType.PaymentUndone, group, settlement)

    fun groupCreated(group: Group) = ActivityEvent(ActivityType.GroupCreated, name = group.name)

    /** Null if nothing people see in [new]'s history is different from [old]. */
    fun groupChanged(old: Group, new: Group): ActivityEvent? =
      new.changesFrom(old).takeIf { it.isNotEmpty() }
        ?.let { ActivityEvent(ActivityType.GroupChanged, name = new.name, changes = it) }

    /** [participant] was added without editing the rest of [group]. */
    fun participantAdded(group: Group, participant: Participant) = ActivityEvent(
      ActivityType.GroupChanged,
      name = group.name,
      changes = listOf(ActivityChange(ActivityChangeKind.ParticipantAdded, person = participant.name)),
    )

    fun joined() = ActivityEvent(ActivityType.Joined)

    /** [oldId] is who they had said they were, null if nobody. Null if it's still the same. */
    fun identityChanged(group: Group, oldId: String?, newId: String): ActivityEvent? =
      if (oldId == newId) null else ActivityEvent(ActivityType.IdentityChanged, from = oldId?.let(group::nameOf))

    fun left() = ActivityEvent(ActivityType.Left)

    /** [participantId] is who the removed member had said they were. */
    fun memberRemoved(group: Group, participantId: String?) =
      ActivityEvent(ActivityType.MemberRemoved, name = participantId?.let(group::nameOf))

    fun linkReset() = ActivityEvent(ActivityType.LinkReset)

    private fun payment(type: ActivityType, group: Group, settlement: Settlement) = ActivityEvent(
      type = type,
      amount = group.money(settlement.minorUnits),
      from = group.nameOf(settlement.fromId),
      to = group.nameOf(settlement.toId),
    )
  }
}

/** An [event] in a group's history. */
data class ActivityEntry(
  val id: String,
  /** The account that did it. */
  val uid: String,
  /** Who that account had said it was in the group; null if it hadn't, or it couldn't tell. */
  val participantId: String?,
  val event: ActivityEvent,
  /** When it was done, by the clock of the device that did it. */
  val at: Instant,
  /** When it reached the server, by the server's clock; null until it has. */
  val recordedAt: Instant?,
)

/**
 * A group's latest activity, newest first. [isUpToDate] is false while [entries] are only what this
 * device has stored, which may be missing some: until the server answers, so as long as it's offline.
 */
data class ActivityLog(val entries: List<ActivityEntry>, val isUpToDate: Boolean)

private fun Group.nameOf(participantId: String): String? = participants.firstOrNull { it.id == participantId }?.name

/**
 * What's different in this expense from [old], in the order the form has it. Who paid how much is
 * left out while one same person pays it all, since the total says it.
 */
fun Expense.changesFrom(old: Expense, group: Group): List<ActivityChange> = buildList {
  if (name != old.name) add(ActivityChange(ActivityChangeKind.Name, from = old.name, to = name))
  if (icon != old.icon) add(ActivityChange(ActivityChangeKind.Icon))
  if (date != old.date) add(ActivityChange(ActivityChangeKind.Date, from = old.date.toString(), to = date.toString()))
  if (total != old.total) {
    add(ActivityChange(ActivityChangeKind.Total, fromAmount = group.money(old.total), toAmount = group.money(total)))
  }
  val payerIds = (old.payers + payers).map { it.participantId }.distinct()
  if (payerIds.size > 1) {
    payerIds.forEach { id ->
      val before = old.payers.filter { it.participantId == id }.sumOf { it.minorUnits }
      val after = payers.filter { it.participantId == id }.sumOf { it.minorUnits }
      if (before != after) {
        add(ActivityChange(ActivityChangeKind.Payer, group.nameOf(id), fromAmount = group.money(before), toAmount = group.money(after)))
      }
    }
  }
  (beneficiaryIds - old.beneficiaryIds.toSet()).forEach {
    add(ActivityChange(ActivityChangeKind.SplitAdded, group.nameOf(it)))
  }
  (old.beneficiaryIds - beneficiaryIds.toSet()).forEach {
    add(ActivityChange(ActivityChangeKind.SplitRemoved, group.nameOf(it)))
  }
}

/** What's different in this group from [old], in the order the form has it. Avatar colors and order don't count. */
fun Group.changesFrom(old: Group): List<ActivityChange> = buildList {
  if (name != old.name) add(ActivityChange(ActivityChangeKind.Name, from = old.name, to = name))
  if (description != old.description) {
    add(ActivityChange(ActivityChangeKind.Description, from = old.description, to = description))
  }
  if (icon != old.icon) add(ActivityChange(ActivityChangeKind.Icon))
  if (currency != old.currency) add(ActivityChange(ActivityChangeKind.Currency, from = old.currency, to = currency))
  val before = old.participants.associateBy { it.id }
  participants.forEach { participant ->
    val was = before[participant.id]
    if (was == null) {
      add(ActivityChange(ActivityChangeKind.ParticipantAdded, participant.name))
    } else if (was.name != participant.name) {
      add(ActivityChange(ActivityChangeKind.ParticipantRenamed, from = was.name, to = participant.name))
    }
  }
  val keptIds = participants.map { it.id }.toSet()
  old.participants.filter { it.id !in keptIds }.forEach {
    add(ActivityChange(ActivityChangeKind.ParticipantRemoved, it.name))
  }
}
