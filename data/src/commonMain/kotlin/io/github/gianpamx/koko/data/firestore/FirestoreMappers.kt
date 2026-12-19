package io.github.gianpamx.koko.data.firestore

import dev.gitlive.firebase.firestore.BaseTimestamp
import dev.gitlive.firebase.firestore.Timestamp
import io.github.gianpamx.koko.domain.entity.ActivityChange
import io.github.gianpamx.koko.domain.entity.ActivityChangeKind
import io.github.gianpamx.koko.domain.entity.ActivityEntry
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.ActivityType
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

// Domain → Firestore.

/**
 * The group, shared by everyone in it. Its participants are stored separately (see
 * [Participant.toDocument]) and [Group.meParticipantId] stays on the device. [ownerUid] and
 * [inviteToken] are kept from the stored group; [Group] only knows the latter.
 */
fun Group.toDocument(createdAt: Long, ownerUid: String, inviteToken: String) = GroupDocument(
  name = name,
  description = description,
  icon = icon.name,
  currency = currency,
  participantIds = participants.map { it.id },
  createdAt = createdAt,
  ownerUid = ownerUid,
  inviteToken = inviteToken,
)

fun Participant.toDocument() = ParticipantDocument(name = name, color = color.name)

fun Expense.toDocument() = ExpenseDocument(
  groupId = groupId,
  name = name,
  icon = icon.name,
  date = date.toString(),
  currency = total.currency,
  payers = payers.map { PayerDocument(it.participantId, it.amount.minorUnits) },
  beneficiaryIds = beneficiaryIds,
)

fun Settlement.toDocument(createdAt: Long) = SettlementDocument(
  groupId = groupId,
  fromId = fromId,
  toId = toId,
  amount = amount.minorUnits,
  currency = amount.currency,
  createdAt = createdAt,
)

/** See [ActivityDocument] for who [uid] and [participantId] are and which clocks the times are by. */
fun ActivityEvent.toDocument(uid: String, participantId: String?, at: Long, recordedAt: BaseTimestamp) = ActivityDocument(
  uid = uid,
  participantId = participantId,
  type = type.name,
  expenseId = expenseId,
  name = name,
  amount = amount?.minorUnits,
  currency = amount?.currency,
  from = from,
  to = to,
  changes = changes.map {
    ActivityChangeDocument(
      kind = it.kind.name,
      person = it.person,
      from = it.from,
      to = it.to,
      fromAmount = it.fromAmount?.minorUnits,
      fromCurrency = it.fromAmount?.currency,
      toAmount = it.toAmount?.minorUnits,
      toCurrency = it.toAmount?.currency,
    )
  },
  at = at,
  recordedAt = recordedAt,
)

// Firestore → domain. Enum names this version doesn't know (written by a newer one) fall back to a
// default instead of failing.

/**
 * The group with document id [id], its participants looked up in [participants] (missing ones dropped),
 * and [meParticipantId] as this device stored it (null if it hasn't). [uid] is the person using the
 * app's, to tell whether they own it.
 */
fun GroupDocument.toGroup(
  id: String,
  participants: Map<String, Participant>,
  meParticipantId: String?,
  syncStatus: SyncStatus = SyncStatus.Synced,
  uid: String? = null,
) = Group(
  id = id,
  name = name,
  description = description,
  icon = GroupIcon.entries.firstOrNull { it.name == icon } ?: GroupIcon.Landscape,
  currency = currency,
  participants = participantIds.mapNotNull { participants[it] },
  meParticipantId = meParticipantId,
  syncStatus = syncStatus,
  isOwner = uid != null && ownerUid == uid,
  inviteToken = inviteToken,
)

/**
 * What a group is read from: its document, the participants in its subcollection (by id) and
 * whether any of those has changes the server hasn't confirmed.
 */
data class GroupParts(
  val id: String,
  val document: GroupDocument,
  val participants: Map<String, Participant>,
  val syncStatus: SyncStatus,
) {
  /** The group, with [meParticipantId] as this device stored it; [uid] is the person using the app's. */
  fun toGroup(meParticipantId: String?, uid: String? = null) =
    document.toGroup(id, participants, meParticipantId, syncStatus, uid)
}

/**
 * The groups in [parts] in the order they were created, each with its "me" from [meIds] (groupId →
 * participantId). [uid] is the person using the app's.
 */
fun groupsFrom(parts: List<GroupParts>, meIds: Map<String, String>, uid: String? = null): List<Group> = parts
  .sortedWith(compareBy({ it.document.createdAt }, { it.id }))
  .map { it.toGroup(meIds[it.id], uid) }

/** The member with [uid]; [myUid] is the person using the app's. */
fun MemberDocument.toMember(uid: String, myUid: String?) = Member(
  uid = uid,
  participantId = participantId.ifEmpty { null },
  isMe = uid == myUid,
)

fun ParticipantDocument.toParticipant(id: String) = Participant(
  id = id,
  name = name,
  color = AvatarColor.entries.firstOrNull { it.name == color } ?: AvatarColor.Pink,
)

fun ExpenseDocument.toExpense(id: String, syncStatus: SyncStatus = SyncStatus.Synced) = Expense(
  id = id,
  groupId = groupId,
  name = name,
  icon = ExpenseIcon.entries.firstOrNull { it.name == icon } ?: ExpenseIcon.Receipt,
  date = LocalDate.parse(date),
  payers = payers.map { Payer(it.participantId, Money(it.amount, currency)) },
  beneficiaryIds = beneficiaryIds,
  syncStatus = syncStatus,
)

fun SettlementDocument.toSettlement(id: String, syncStatus: SyncStatus = SyncStatus.Synced) = Settlement(
  id = id,
  groupId = groupId,
  fromId = fromId,
  toId = toId,
  amount = Money(amount, currency),
  syncStatus = syncStatus,
)

fun ActivityDocument.toEntry(id: String) = ActivityEntry(
  id = id,
  uid = uid,
  participantId = participantId,
  event = ActivityEvent(
    type = ActivityType.entries.firstOrNull { it.name == type } ?: ActivityType.Unknown,
    expenseId = expenseId,
    name = name,
    amount = moneyOrNull(amount, currency),
    from = from,
    to = to,
    changes = changes.map { change ->
      ActivityChange(
        kind = ActivityChangeKind.entries.firstOrNull { it.name == change.kind } ?: ActivityChangeKind.Unknown,
        person = change.person,
        from = change.from,
        to = change.to,
        fromAmount = moneyOrNull(change.fromAmount, change.fromCurrency),
        toAmount = moneyOrNull(change.toAmount, change.toCurrency),
      )
    },
  ),
  at = Instant.fromEpochMilliseconds(at),
  recordedAt = (recordedAt as? Timestamp)?.let { Instant.fromEpochSeconds(it.seconds, it.nanoseconds) },
)

private fun moneyOrNull(minorUnits: Long?, currency: String?) =
  if (minorUnits == null || currency == null) null else Money(minorUnits, currency)
