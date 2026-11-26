package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.SyncStatus
import kotlinx.datetime.LocalDate

// Preview fixtures: the sample groups from design/Main.dc.html, the Oaxaca road trip expenses from
// design/Group.dc.html, and made-up ones for the other groups that add up to the totals in
// design/Main.dc.html. The app never stores them; Firestore starts empty.

private val Ana = Participant("ana", "Ana López", AvatarColor.Pink)
private val Luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
private val Sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
private val Diego = Participant("diego", "Diego Paredes", AvatarColor.Orange)
private val Marta = Participant("marta", "Marta Gil", AvatarColor.Purple)
private val Teo = Participant("teo", "Teo Vega", AvatarColor.Sky)
private val Iris = Participant("iris", "Iris Cano", AvatarColor.Red)

internal val SampleGroups = listOf(
  Group(
    id = "oaxaca",
    name = "Oaxaca road trip",
    description = "Long weekend in the valley · mezcal, ruins, tlayudas",
    icon = GroupIcon.Landscape,
    currency = "MXN",
    participants = listOf(Ana, Luis, Sofia, Diego),
    meParticipantId = Ana.id,
  ),
  Group(
    id = "flat",
    name = "Flat 4B",
    description = "Rent, groceries and utilities",
    icon = GroupIcon.Home,
    currency = "MXN",
    participants = listOf(Luis, Sofia, Marta),
    meParticipantId = Luis.id,
  ),
  Group(
    id = "berlin",
    name = "Berlin conference",
    description = "Flights, hotel and dinners",
    icon = GroupIcon.Flight,
    currency = "EUR",
    participants = listOf(Ana, Diego),
    meParticipantId = Ana.id,
  ),
  Group(
    id = "padel",
    name = "Friday padel",
    description = "Court rental and post-game tacos",
    icon = GroupIcon.SportsTennis,
    currency = "MXN",
    participants = listOf(Luis, Diego, Ana, Sofia, Teo, Iris),
    // As if shared from another device: this one hasn't said who it is yet.
    meParticipantId = null,
  ),
)

private fun mxn(pesos: Long, centavos: Long = 0) = Money(pesos * 100 + centavos, "MXN")

private fun eur(euros: Long, cents: Long = 0) = Money(euros * 100 + cents, "EUR")

private val Everyone = listOf("ana", "luis", "sofia", "diego")

private fun expense(
  id: String,
  groupId: String,
  name: String,
  icon: ExpenseIcon,
  date: LocalDate,
  payers: List<Payer>,
  beneficiaryIds: List<String>,
) = Expense(id, groupId, name, icon, date, payers, beneficiaryIds)

/** The Oaxaca ones add up to the $11,740.00 in design/Group.dc.html. */
internal val SampleExpenses = listOf(
  Expense(
    id = "monte-alban",
    groupId = "oaxaca",
    name = "Monte Albán tickets",
    icon = ExpenseIcon.Ticket,
    date = LocalDate(2024, 11, 9),
    payers = listOf(Payer("sofia", mxn(380))),
    beneficiaryIds = Everyone,
  ),
  Expense(
    id = "mezcal",
    groupId = "oaxaca",
    name = "Mezcal tasting",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer("ana", mxn(1_400)), Payer("sofia", mxn(1_000))),
    beneficiaryIds = Everyone,
  ),
  Expense(
    id = "gas",
    groupId = "oaxaca",
    name = "Gas",
    icon = ExpenseIcon.Gas,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer("luis", mxn(1_200))),
    beneficiaryIds = Everyone,
    // As if just added offline, so the previews show the sync icon.
    syncStatus = SyncStatus.Pending,
  ),
  Expense(
    id = "tlayudas",
    groupId = "oaxaca",
    name = "Tlayudas dinner",
    icon = ExpenseIcon.Restaurant,
    date = LocalDate(2024, 11, 7),
    payers = listOf(Payer("luis", mxn(960))),
    beneficiaryIds = listOf("ana", "luis", "sofia"),
  ),
  Expense(
    id = "airbnb",
    groupId = "oaxaca",
    name = "Airbnb in Centro",
    icon = ExpenseIcon.Lodging,
    date = LocalDate(2024, 11, 7),
    payers = listOf(Payer("diego", mxn(6_800))),
    beneficiaryIds = Everyone,
  ),
  // Flat 4B: $38,215.50
  expense(
    "flat-rent", "flat", "November rent", ExpenseIcon.Lodging, LocalDate(2024, 11, 1),
    listOf(Payer("marta", mxn(30_000))), listOf("luis", "sofia", "marta"),
  ),
  expense(
    "flat-groceries", "flat", "Groceries", ExpenseIcon.Groceries, LocalDate(2024, 11, 4),
    listOf(Payer("luis", mxn(5_215, 50))), listOf("luis", "sofia", "marta"),
  ),
  expense(
    "flat-utilities", "flat", "Electricity and internet", ExpenseIcon.Receipt, LocalDate(2024, 11, 5),
    listOf(Payer("sofia", mxn(3_000))), listOf("luis", "sofia", "marta"),
  ),
  // Berlin conference: €1,284.40
  expense(
    "berlin-flights", "berlin", "Flights", ExpenseIcon.Travel, LocalDate(2024, 10, 14),
    listOf(Payer("ana", eur(820))), listOf("ana", "diego"),
  ),
  expense(
    "berlin-hotel", "berlin", "Hotel in Mitte", ExpenseIcon.Lodging, LocalDate(2024, 10, 14),
    listOf(Payer("diego", eur(380))), listOf("ana", "diego"),
  ),
  expense(
    "berlin-dinner", "berlin", "Team dinner", ExpenseIcon.Restaurant, LocalDate(2024, 10, 15),
    listOf(Payer("diego", eur(84, 40))), listOf("ana", "diego"),
  ),
  // Friday padel: $4,860.00
  expense(
    "padel-court", "padel", "Court rental", ExpenseIcon.Ticket, LocalDate(2024, 11, 8),
    listOf(Payer("teo", mxn(2_400))), listOf("luis", "diego", "ana", "sofia", "teo", "iris"),
  ),
  expense(
    "padel-tacos", "padel", "Post-game tacos", ExpenseIcon.Restaurant, LocalDate(2024, 11, 8),
    listOf(Payer("iris", mxn(2_460))), listOf("luis", "diego", "ana", "sofia", "teo", "iris"),
  ),
)

/** [SampleGroups] with the totals of [SampleExpenses], for previews. */
internal val SampleGroupSummaries =
  SampleGroups.map { group -> GroupSummary.of(group, SampleExpenses.filter { it.groupId == group.id }) }
