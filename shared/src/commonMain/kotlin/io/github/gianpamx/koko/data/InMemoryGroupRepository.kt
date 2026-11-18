package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Mock data until persistence exists. Serves the sample groups from design/Main.dc.html. */
class InMemoryGroupRepository : GroupRepository {
  private val summaries = MutableStateFlow(SampleGroupSummaries)

  // Until expenses exist, every participant of a sample group counts as having some, so the Edit
  // group screen shows them locked as in design/EditGroup.dc.html. New groups have none.
  private val withExpenses =
    SampleGroupSummaries.associate { summary -> summary.group.id to summary.group.participants.map { it.id }.toSet() }

  override fun observeGroupSummaries(): Flow<List<GroupSummary>> = summaries

  override suspend fun getGroup(id: String): Group? =
    summaries.value.firstOrNull { it.group.id == id }?.group

  override suspend fun createGroup(group: Group) {
    summaries.update { it + GroupSummary(group, Money.zero(group.currency)) }
  }

  override suspend fun updateGroup(group: Group) {
    summaries.update { list ->
      list.map { if (it.group.id == group.id) it.copy(group = group) else it }
    }
  }

  override suspend fun deleteGroup(id: String) {
    summaries.update { list -> list.filterNot { it.group.id == id } }
  }

  override suspend fun getParticipantIdsWithExpenses(groupId: String): Set<String> =
    if (summaries.value.any { it.group.id == groupId }) withExpenses[groupId].orEmpty() else emptySet()
}

private val Ana = Participant("ana", "Ana López", AvatarColor.Pink)
private val Luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
private val Sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
private val Diego = Participant("diego", "Diego Paredes", AvatarColor.Orange)
private val Marta = Participant("marta", "Marta Gil", AvatarColor.Purple)
private val Teo = Participant("teo", "Teo Vega", AvatarColor.Sky)
private val Iris = Participant("iris", "Iris Cano", AvatarColor.Red)

internal val SampleGroupSummaries = listOf(
  GroupSummary(
    group = Group(
      id = "oaxaca",
      name = "Oaxaca road trip",
      description = "Long weekend in the valley · mezcal, ruins, tlayudas",
      icon = GroupIcon.Landscape,
      currency = "MXN",
      participants = listOf(Ana, Luis, Sofia, Diego),
      meParticipantId = Ana.id,
    ),
    totalSpent = Money(1_174_000, "MXN"),
  ),
  GroupSummary(
    group = Group(
      id = "flat",
      name = "Flat 4B",
      description = "Rent, groceries and utilities",
      icon = GroupIcon.Home,
      currency = "MXN",
      participants = listOf(Luis, Sofia, Marta),
      meParticipantId = Luis.id,
    ),
    totalSpent = Money(3_821_550, "MXN"),
  ),
  GroupSummary(
    group = Group(
      id = "berlin",
      name = "Berlin conference",
      description = "Flights, hotel and dinners",
      icon = GroupIcon.Flight,
      currency = "EUR",
      participants = listOf(Ana, Diego),
      meParticipantId = Ana.id,
    ),
    totalSpent = Money(128_440, "EUR"),
  ),
  GroupSummary(
    group = Group(
      id = "padel",
      name = "Friday padel",
      description = "Court rental and post-game tacos",
      icon = GroupIcon.SportsTennis,
      currency = "MXN",
      participants = listOf(Luis, Diego, Ana, Sofia, Teo, Iris),
      meParticipantId = Ana.id,
    ),
    totalSpent = Money(486_000, "MXN"),
  ),
)
