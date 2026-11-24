package com.example.insurancesystem.transaction;

import com.example.insurancesystem.ledger.LedgerRepository;
import com.example.insurancesystem.payout.PayoutRepository;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import org.springframework.transaction.annotation.Transactional;

public class PayoutWithTransactionExperimentService {
	private final ReceiptRepository receiptRepository;
	private final PayoutRepository payoutRepository;
	private final LedgerRepository ledgerRepository;

	public PayoutWithTransactionExperimentService(
			ReceiptRepository receiptRepository,
			PayoutRepository payoutRepository,
			LedgerRepository ledgerRepository
	) {
		this.receiptRepository = receiptRepository;
		this.payoutRepository = payoutRepository;
		this.ledgerRepository = ledgerRepository;
	}

	@Transactional
	public void payoutWithFailure(long receiptId, long managerId, long amount) {
		int updated = receiptRepository.updateStatus(
				receiptId,
				managerId,
				ReceiptStatus.APPROVED,
				ReceiptStatus.PAYMENT_COMPLETED
		);
		if (updated != 1) {
			throw new IllegalStateException("접수 상태 변경에 실패했습니다.");
		}

		payoutRepository.create(receiptId, amount);

		throw new RuntimeException("원장 저장 직전 강제 예외");

		// 이 실험에서는 원장 저장까지 도달하지 않는다.
		// ledgerRepository.create("PAYOUT", payout.getId(), "CLAIM_EXPENSE", LedgerEntryType.DEBIT, amount);
	}
}
