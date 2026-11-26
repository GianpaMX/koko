package io.github.gianpamx.koko.data.firestore

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.entity.SyncStatus
import kotlinx.datetime.LocalDate

// Domain → Firestore.

/**
 * The group, shared by everyone in it. Its participants are stored separately (see
 * [Participant.toDocument]) and [Group.meParticipantId] stays on the device.
 */
fun Group.toDocument(createdAt: Long) = GroupDocument(
  name = name,
  description = description,
  icon = icon.name,
  currency = currency,
  participantIds = participants.map { it.id },
  createdAt = createdAt,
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

// Firestore → domain. Enum names this version doesn't know (written by a newer one) fall back to a
// default instead of failing.

/**
 * The group with document id [id], its participants looked up in [participants] (missing ones dropped),
 * and [meParticipantId] as this device stored it (null if it hasn't).
 */
fun GroupDocument.toGroup(
  id: String,
  participants: Map<String, Participant>,
  meParticipantId: String?,
  syncStatus: SyncStatus = SyncStatus.Synced,
) = Group(
  id = id,
  name = name,
  description = description,
  icon = GroupIcon.entries.firstOrNull { it.name == icon } ?: GroupIcon.Landscape,
  currency = currency,
  participants = participantIds.mapNotNull { participants[it] },
  meParticipantId = meParticipantId,
  syncStatus = syncStatus,
)

/**
 * The groups in [groups] (document id → document) in the order they were created, each with its
 * participants looked up in [participants] and its "me" from [meIds] (groupId → participantId). A
 * group is pending when its document or any of its participants' is in [pendingIds].
 */
fun groupsFrom(
  groups: List<Pair<String, GroupDocument>>,
  participants: Map<String, Participant>,
  meIds: Map<String, String>,
  pendingIds: Set<String> = emptySet(),
): List<Group> = groups
  .sortedWith(compareBy({ it.second.createdAt }, { it.first }))
  .map { (id, document) ->
    val pending = id in pendingIds || document.participantIds.any { it in pendingIds }
    document.toGroup(id, participants, meIds[id], if (pending) SyncStatus.Pending else SyncStatus.Synced)
  }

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
