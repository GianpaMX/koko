package io.github.gianpamx.koko.data.firestore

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
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FirestoreMappersTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val oaxaca = Group(
    id = "oaxaca",
    name = "Oaxaca road trip",
    description = "Long weekend in the valley",
    icon = GroupIcon.Landscape,
    currency = "MXN",
    participants = listOf(ana, luis, sofia),
    meParticipantId = ana.id,
  )
  private val mezcal = Expense(
    id = "mezcal",
    groupId = oaxaca.id,
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer(ana.id, Money(140_000, "MXN")), Payer(sofia.id, Money(100_000, "MXN"))),
    beneficiaryIds = listOf(ana.id, luis.id, sofia.id),
  )

  @Test
  fun aGroupKeepsItsParticipantsByIdInOrderAndMeOnTheDevice() {
    val document = oaxaca.toDocument(1_700_000_000_000, ownerUid = "owner", inviteToken = "token")

    assertEquals(
      GroupDocument(
        "Oaxaca road trip", "Long weekend in the valley", "Landscape", "MXN", listOf("ana", "luis", "sofia"), 1_700_000_000_000,
        ownerUid = "owner",
        inviteToken = "token",
      ),
      document,
    )
    val participants = oaxaca.participants.associate { it.id to it.toDocument().toParticipant(it.id) }
    assertEquals(
      oaxaca.copy(isOwner = true, inviteToken = "token"),
      document.toGroup(oaxaca.id, participants, meParticipantId = ana.id, uid = "owner"),
    )
    // Someone else's device: same group, their own "me", and they don't own it.
    assertEquals(
      oaxaca.copy(meParticipantId = luis.id, inviteToken = "token"),
      document.toGroup(oaxaca.id, participants, meParticipantId = luis.id, uid = "someone"),
    )
  }

  @Test
  fun aGroupDropsParticipantsThatAreMissing() {
    val group = oaxaca.toDocument(0, ownerUid = "owner", inviteToken = "token").toGroup(oaxaca.id, mapOf(ana.id to ana, sofia.id to sofia), ana.id)

    assertEquals(listOf(ana, sofia), group.participants)
  }

  @Test
  fun groupsAreListedInTheOrderTheyWereCreatedWithThisDevicesMe() {
    val flat = oaxaca.copy(id = "flat", name = "Flat", participants = listOf(luis))
    val participants = listOf(ana, luis, sofia).associateBy { it.id }

    val groups = groupsFrom(
      parts = listOf(
        GroupParts("flat", flat.toDocument(2, ownerUid = "owner", inviteToken = "token"), participants, SyncStatus.Synced),
        GroupParts("oaxaca", oaxaca.toDocument(1, ownerUid = "owner", inviteToken = "token"), participants, SyncStatus.Synced),
      ),
      meIds = mapOf("oaxaca" to sofia.id, "flat" to luis.id),
    )

    assertEquals(
      listOf(oaxaca.copy(meParticipantId = sofia.id), flat.copy(meParticipantId = luis.id)).map { it.copy(inviteToken = "token") },
      groups,
    )
  }

  @Test
  fun aGroupKeepsTheSyncStatusOfItsParts() {
    val parts = GroupParts("oaxaca", oaxaca.toDocument(1, ownerUid = "owner", inviteToken = "token"), listOf(ana, luis, sofia).associateBy { it.id }, SyncStatus.Pending)

    assertEquals(SyncStatus.Pending, parts.toGroup(meParticipantId = null).syncStatus)
  }

  @Test
  fun aMemberWithoutAParticipantHasNotSaidWhoTheyAre() {
    assertEquals(Member("u1", null, isMe = true), MemberDocument(invite = "token").toMember("u1", myUid = "u1"))
    assertEquals(Member("u2", "ana", isMe = false), MemberDocument("token", "ana", 5).toMember("u2", myUid = "u1"))
  }

  @Test
  fun aParticipantIsANameAndAColor() {
    assertEquals(ParticipantDocument("Ana López", "Pink"), ana.toDocument())
    assertEquals(ana, ana.toDocument().toParticipant("ana"))
  }

  @Test
  fun anExpenseStoresMinorUnitsAndAnIsoDate() {
    val document = mezcal.toDocument()

    assertEquals(
      ExpenseDocument(
        groupId = "oaxaca",
        name = "Mezcal tasting",
        icon = "Drinks",
        date = "2024-11-08",
        currency = "MXN",
        payers = listOf(PayerDocument("ana", 140_000), PayerDocument("sofia", 100_000)),
        beneficiaryIds = listOf("ana", "luis", "sofia"),
      ),
      document,
    )
    assertEquals(mezcal, document.toExpense("mezcal"))
  }

  @Test
  fun aSettlementRoundTrips() {
    val settlement = Settlement("s1", oaxaca.id, ana.id, luis.id, Money(161_500, "MXN"))

    assertEquals(SettlementDocument("oaxaca", "ana", "luis", 161_500, "MXN", 42), settlement.toDocument(createdAt = 42))
    assertEquals(settlement, settlement.toDocument(42).toSettlement("s1"))
  }

  @Test
  fun everyExpenseIconIsReadAsItWasStored() {
    ExpenseIcon.entries.forEach { icon ->
      assertEquals(icon, mezcal.copy(icon = icon).toDocument().toExpense("mezcal").icon)
    }
  }

  @Test
  fun unknownIconsAndColorsFallBackToADefault() {
    assertEquals(GroupIcon.Landscape, oaxaca.toDocument(0, ownerUid = "owner", inviteToken = "token").copy(icon = "Rocket").toGroup("oaxaca", emptyMap(), ana.id).icon)
    assertEquals(AvatarColor.Pink, ParticipantDocument("Ana", "Teal").toParticipant("ana").color)
    assertEquals(ExpenseIcon.Receipt, mezcal.toDocument().copy(icon = "Rocket").toExpense("mezcal").icon)
  }

  @Test
  fun activityKeepsWhatHappened() {
    val event = ActivityEvent(
      ActivityType.ExpenseChanged, "mezcal", "Mezcal", Money(100, "MXN"), from = "Ana", to = "Luis",
      changes = listOf(
        ActivityChange(ActivityChangeKind.Total, fromAmount = Money(100, "MXN"), toAmount = Money(200, "EUR")),
        ActivityChange(ActivityChangeKind.Name, from = "Beer", to = "Mezcal"),
        ActivityChange(ActivityChangeKind.SplitAdded, person = "Luis"),
      ),
    )

    assertEquals(
      ActivityEntry("a", "uid", "ana", event, Instant.fromEpochMilliseconds(1_500), Instant.fromEpochSeconds(2, 5)),
      event.toDocument("uid", "ana", at = 1_500, recordedAt = Timestamp(2, 5)).toEntry("a"),
    )
    // Until the server has it there's no server time.
    assertNull(event.toDocument("uid", null, at = 0, recordedAt = Timestamp.ServerTimestamp).toEntry("a").recordedAt)
  }

  @Test
  fun activityFromANewerVersionIsUnknown() {
    val event = ActivityDocument(type = "Archived", changes = listOf(ActivityChangeDocument(kind = "Tags"))).toEntry("a").event

    assertEquals(ActivityEvent(ActivityType.Unknown, changes = listOf(ActivityChange(ActivityChangeKind.Unknown))), event)
  }
}
