package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Settlement
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository

/** Records that [fromId] paid [toId] [minorUnits] of group [groupId]'s currency, which moves their balances. */
class RecordSettlement(
  private val groupRepository: GroupRepository,
  private val settlementRepository: SettlementRepository,
  private val idGenerator: IdGenerator,
) {
  suspend operator fun invoke(groupId: String, fromId: String, toId: String, minorUnits: Long): Settlement {
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No group $groupId" }
    val participantIds = group.participants.map { it.id }.toSet()
    require(fromId in participantIds && toId in participantIds) { "Only participants can settle up" }
    val settlement = Settlement(idGenerator.newId(), groupId, fromId, toId, minorUnits)
    settlementRepository.createSettlement(settlement, ActivityEvent.paymentRecorded(group, settlement))
    return settlement
  }
}
