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
	private String account;
	private LedgerEntryType entryType;
	private long amount;
	private LocalDateTime createdAt;
}
