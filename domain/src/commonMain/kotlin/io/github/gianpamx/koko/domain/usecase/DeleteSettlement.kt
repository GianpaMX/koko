package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.first

/** Forgets a recorded settlement; the balances go back to what they were before it. */
class DeleteSettlement(
  private val groupRepository: GroupRepository,
  private val settlementRepository: SettlementRepository,
) {
  suspend operator fun invoke(groupId: String, settlementId: String) {
    val group = requireNotNull(groupRepository.getGroup(groupId)) { "No group $groupId" }
    // Someone else may have undone it already.
    val settlement = settlementRepository.observeSettlements(groupId).first().firstOrNull { it.id == settlementId } ?: return
    settlementRepository.deleteSettlement(groupId, settlementId, ActivityEvent.paymentUndone(group, settlement))
  }
}
