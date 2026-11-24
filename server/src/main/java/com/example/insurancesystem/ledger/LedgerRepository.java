package com.example.insurancesystem.ledger;

public interface LedgerRepository {
	LedgerEntry create(
			String referenceType,
			long referenceId,
			String account,
			LedgerEntryType entryType,
			long amount
	);
}
