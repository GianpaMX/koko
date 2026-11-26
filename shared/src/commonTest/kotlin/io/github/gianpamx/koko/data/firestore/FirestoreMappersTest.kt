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
    val document = oaxaca.toDocument(createdAt = 1_700_000_000_000)

    assertEquals(
      GroupDocument("Oaxaca road trip", "Long weekend in the valley", "Landscape", "MXN", listOf("ana", "luis", "sofia"), 1_700_000_000_000),
      document,
    )
    val participants = oaxaca.participants.associate { it.id to it.toDocument().toParticipant(it.id) }
    assertEquals(oaxaca, document.toGroup(oaxaca.id, participants, meParticipantId = ana.id))
    // Someone else's device: same group, their own "me".
    assertEquals(oaxaca.copy(meParticipantId = luis.id), document.toGroup(oaxaca.id, participants, meParticipantId = luis.id))
  }

  @Test
  fun aGroupDropsParticipantsThatAreMissing() {
    val group = oaxaca.toDocument(0).toGroup(oaxaca.id, mapOf(ana.id to ana, sofia.id to sofia), ana.id)

    assertEquals(listOf(ana, sofia), group.participants)
  }

  @Test
  fun groupsAreListedInTheOrderTheyWereCreatedWithThisDevicesMe() {
    val flat = oaxaca.copy(id = "flat", name = "Flat", participants = listOf(luis))
    val participants = listOf(ana, luis, sofia).associateBy { it.id }

    val groups = groupsFrom(
      groups = listOf("flat" to flat.toDocument(createdAt = 2), "oaxaca" to oaxaca.toDocument(createdAt = 1)),
      participants = participants,
      meIds = mapOf("oaxaca" to sofia.id, "flat" to luis.id),
    )

    assertEquals(listOf(oaxaca.copy(meParticipantId = sofia.id), flat.copy(meParticipantId = luis.id)), groups)
  }

  @Test
  fun aGroupIsPendingWhenItsDocumentOrOneOfItsParticipantsIs() {
    val flat = oaxaca.copy(id = "flat", participants = listOf(luis))
    val berlin = oaxaca.copy(id = "berlin", participants = listOf(ana))
    val documents = listOf(
      "oaxaca" to oaxaca.copy(participants = listOf(sofia)).toDocument(1),
      "flat" to flat.toDocument(2),
      "berlin" to berlin.toDocument(3),
    )

    val groups = groupsFrom(documents, listOf(ana, luis, sofia).associateBy { it.id }, emptyMap(), setOf("flat", sofia.id))

    assertEquals(
      listOf(SyncStatus.Pending, SyncStatus.Pending, SyncStatus.Synced),
      groups.map { it.syncStatus },
    )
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
  fun unknownIconsAndColorsFallBackToADefault() {
    assertEquals(GroupIcon.Landscape, oaxaca.toDocument(0).copy(icon = "Rocket").toGroup("oaxaca", emptyMap(), ana.id).icon)
    assertEquals(AvatarColor.Pink, ParticipantDocument("Ana", "Teal").toParticipant("ana").color)
    assertEquals(ExpenseIcon.Receipt, mezcal.toDocument().copy(icon = "Rocket").toExpense("mezcal").icon)
  }
}
