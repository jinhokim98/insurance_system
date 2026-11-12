package com.example.insurancesystem.ledger;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class LedgerEntry {
	private long id;
	private String referenceType;
	private long referenceId;
	private String debitAccount;
	private String creditAccount;
	private long amount;
	private LocalDateTime createdAt;
}
