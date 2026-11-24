package com.example.insurancesystem.ledger;

public interface LedgerService {

	void recordDoubleEntry(
			String referenceType,
			long referenceId,
			String debitAccount,
			String creditAccount,
			long amount
	);
}
