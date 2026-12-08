package io.github.gianpamx.koko.data.firestore

import dev.gitlive.firebase.firestore.CollectionReference
import dev.gitlive.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

/**
 * Koko's Firestore collections. [Groups] is the only top-level one; everything else lives under its
 * group, `groups/{groupId}/participants|expenses|settlements`, so a group's id is the only way to
 * reach it (see firestore.rules, which don't let anyone list the groups). Every document's id is its
 * Firestore document id, which is never repeated as a field.
 */
object FirestoreCollections {
  const val Groups = "groups"
  const val Participants = "participants"
  const val Expenses = "expenses"
  const val Settlements = "settlements"
}

/** Subcollection [name] (one of [FirestoreCollections]' others) of group [groupId]. */
fun FirebaseFirestore.groupCollection(groupId: String, name: String): CollectionReference =
  collection(FirestoreCollections.Groups).document(groupId).collection(name)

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

/** A participant, in its group's [FirestoreCollections.Participants]. */
@Serializable
data class ParticipantDocument(
  val name: String = "",
  /** An `AvatarColor` name. */
  val color: String = "",
)

/**
 * An expense, in its group's [FirestoreCollections.Expenses]. Amounts are minor units of [currency].
 * [groupId] repeats the path's group; the rules check that they match.
 */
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

/**
 * A settlement, in its group's [FirestoreCollections.Settlements]: [fromId] paid [toId] [amount] minor
 * units. [groupId] repeats the path's group; the rules check that they match.
 */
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
