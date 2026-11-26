package io.github.gianpamx.koko.data

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.GroupSummary
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/**
 * Mock data until persistence exists. Serves the sample groups from design/Main.dc.html. Who "me"
 * is comes from [meParticipantRepository] (device storage) when it has one for the group; the
 * sample groups fall back to their own.
 */
class InMemoryGroupRepository(private val meParticipantRepository: MeParticipantRepository) : GroupRepository {
  private val groups = MutableStateFlow(SampleGroups)

  override fun observeGroups(): Flow<List<Group>> =
    combine(groups, meParticipantRepository.observeMeParticipantIds()) { list, meIds ->
      list.map { it.withMe(meIds[it.id]) }
    }

  override suspend fun getGroup(id: String): Group? =
    groups.value.firstOrNull { it.id == id }?.withMe(meParticipantRepository.getMeParticipantId(id))

  override suspend fun createGroup(group: Group) {
    groups.update { it + group }
  }

  override suspend fun updateGroup(group: Group) {
    groups.update { list -> list.map { if (it.id == group.id) group else it } }
  }

  override suspend fun deleteGroup(id: String) {
    groups.update { list -> list.filterNot { it.id == id } }
  }

  private fun Group.withMe(meParticipantId: String?) =
    if (meParticipantId == null) this else copy(meParticipantId = meParticipantId)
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
    // As if shared from another device: this one hasn't said who it is yet.
    meParticipantId = null,
  ),
)

/** [SampleGroups] with the totals of [SampleExpenses], for previews. */
internal val SampleGroupSummaries =
  SampleGroups.map { group -> GroupSummary.of(group, SampleExpenses.filter { it.groupId == group.id }) }
