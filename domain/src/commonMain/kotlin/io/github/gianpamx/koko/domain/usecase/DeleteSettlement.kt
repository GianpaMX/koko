package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.repository.SettlementRepository

/** Forgets a recorded settlement; the balances go back to what they were before it. */
class DeleteSettlement(private val settlementRepository: SettlementRepository) {
  suspend operator fun invoke(groupId: String, settlementId: String) =
    settlementRepository.deleteSettlement(groupId, settlementId)
}
