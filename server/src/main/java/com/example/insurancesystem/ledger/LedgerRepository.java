package com.example.insurancesystem.ledger;

public interface LedgerRepository {
	LedgerEntry create(String referenceType, long referenceId, String debitAccount,
	                   String creditAccount, long amount);
}
