package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Mock data until persistence exists. Serves the sample groups from design/Main.dc.html. */
class InMemoryGroupRepository : GroupRepository {
  private val groups = MutableStateFlow(SampleGroups)

  override fun observeGroups(): Flow<List<Group>> = groups

  override suspend fun getGroup(id: String): Group? = groups.value.firstOrNull { it.id == id }

  override suspend fun createGroup(group: Group) {
    groups.update { it + group }
  }

  override suspend fun updateGroup(group: Group) {
    groups.update { list -> list.map { if (it.id == group.id) group else it } }
  }

  override suspend fun deleteGroup(id: String) {
    groups.update { list -> list.filterNot { it.id == id } }
  }
}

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
    meParticipantId = Ana.id,
  ),
)

/** [SampleGroups] with the totals of [SampleExpenses], for previews. */
internal val SampleGroupSummaries =
  SampleGroups.map { group -> GroupSummary.of(group, SampleExpenses.filter { it.groupId == group.id }) }
