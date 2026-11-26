package io.github.gianpamx.koko.data.firestore

import kotlinx.serialization.Serializable

/**
 * Koko's top-level Firestore collections. Every document's id is its Firestore document id, which
 * is never repeated as a field.
 */
object FirestoreCollections {
  const val Groups = "groups"
  const val Participants = "participants"
  const val Expenses = "expenses"
  const val Settlements = "settlements"
}

/**
 * A group in [FirestoreCollections.Groups]. Its participants are [ParticipantDocument]s, by id. Which of
 * them is "me" differs per device, so it's kept on the device rather than here.
 */
@Serializable
data class GroupDocument(
  val name: String = "",
  val description: String = "",
  /** A `GroupIcon` name. */
  val icon: String = "",
  /** ISO 4217 code, e.g. "MXN". */
  val currency: String = "",
  /** Ids in [FirestoreCollections.Participants], in the group's order. */
  val participantIds: List<String> = emptyList(),
  /** When it was created, in epoch milliseconds. Groups are listed in this order. */
  val createdAt: Long = 0,
)

/** A participant in [FirestoreCollections.Participants]. */
@Serializable
data class ParticipantDocument(
  val name: String = "",
  /** An `AvatarColor` name. */
  val color: String = "",
)

/** An expense in [FirestoreCollections.Expenses]. Amounts are minor units of [currency]. */
@Serializable
data class ExpenseDocument(
  val groupId: String = "",
  val name: String = "",
  /** An `ExpenseIcon` name. */
  val icon: String = "",
  /** ISO 8601 calendar date, e.g. "2024-11-08". */
  val date: String = "",
  val currency: String = "",
  val payers: List<PayerDocument> = emptyList(),
  /** Ids in [FirestoreCollections.Participants], in the group's order. */
  val beneficiaryIds: List<String> = emptyList(),
)

/** Someone who paid [amount] minor units towards an expense. */
@Serializable
data class PayerDocument(
  val participantId: String = "",
  val amount: Long = 0,
)

/** A settlement in [FirestoreCollections.Settlements]: [fromId] paid [toId] [amount] minor units. */
@Serializable
data class SettlementDocument(
  val groupId: String = "",
  val fromId: String = "",
  val toId: String = "",
  val amount: Long = 0,
  val currency: String = "",
  /** When it was recorded, in epoch milliseconds. A group's settlements are listed in this order. */
  val createdAt: Long = 0,
)
