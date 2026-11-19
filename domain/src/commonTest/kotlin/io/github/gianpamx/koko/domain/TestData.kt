package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import kotlinx.datetime.LocalDate

/** An expense of [groupId] that [payerId] paid alone; split with [beneficiaryIds]. */
fun testExpense(
  id: String,
  groupId: String,
  minorUnits: Long,
  payerId: String = "ana",
  beneficiaryIds: List<String> = listOf(payerId),
  currency: String = "MXN",
) = Expense(
  id = id,
  groupId = groupId,
  name = id,
  icon = ExpenseIcon.Receipt,
  date = LocalDate(2024, 11, 9),
  payers = listOf(Payer(payerId, Money(minorUnits, currency))),
  beneficiaryIds = beneficiaryIds,
)

private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
private val diego = Participant("diego", "Diego Paredes", AvatarColor.Orange)

/** The group of design/Balances.dc.html. */
val oaxaca = Group("oaxaca", "Oaxaca road trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis, sofia, diego), ana.id)

/** The expenses of design/Balances.dc.html. */
val oaxacaExpenses: List<Expense> = run {
  val all = listOf(ana.id, luis.id, sofia.id, diego.id)
  fun expense(id: String, payers: List<Pair<String, Long>>, beneficiaryIds: List<String> = all) = Expense(
    id = id,
    groupId = oaxaca.id,
    name = id,
    icon = ExpenseIcon.Receipt,
    date = LocalDate(2024, 11, 9),
    payers = payers.map { (participantId, units) -> Payer(participantId, Money(units, "MXN")) },
    beneficiaryIds = beneficiaryIds,
  )
  listOf(
    expense("tickets", listOf(sofia.id to 38_000)),
    expense("mezcal", listOf(ana.id to 140_000, sofia.id to 100_000)),
    expense("gas", listOf(luis.id to 120_000)),
    expense("tlayudas", listOf(luis.id to 96_000), listOf(ana.id, luis.id, sofia.id)),
    expense("airbnb", listOf(diego.id to 680_000)),
  )
}
