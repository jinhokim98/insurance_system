package com.example.insurancesystem.payout;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class Payout {
	private long id;
	private long receiptId;
	private long amount;
	private LocalDateTime paidAt;
}
