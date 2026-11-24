package com.example.insurancesystem.ledger;

import org.springframework.stereotype.Service;

@Service
public class LedgerServiceImpl implements LedgerService {

	private final LedgerRepository ledgerRepository;

	public LedgerServiceImpl(LedgerRepository ledgerRepository) {
		this.ledgerRepository = ledgerRepository;
	}

	@Override
	public void recordDoubleEntry(
			String referenceType,
			long referenceId,
			String debitAccount,
			String creditAccount,
			long amount
	) {
		if (amount <= 0) {
			throw new IllegalArgumentException("원장 금액은 0보다 커야 합니다.");
		}
		if (debitAccount.equals(creditAccount)) {
			throw new IllegalArgumentException("차변 계정과 대변 계정은 달라야 합니다.");
		}

		ledgerRepository.create(
				referenceType,
				referenceId,
				debitAccount,
				LedgerEntryType.DEBIT,
				amount
		);
		ledgerRepository.create(
				referenceType,
				referenceId,
				creditAccount,
				LedgerEntryType.CREDIT,
				amount
		);
	}
}
