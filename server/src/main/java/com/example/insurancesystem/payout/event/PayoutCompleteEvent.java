package com.example.insurancesystem.payout.event;

public record PayoutCompleteEvent(
		long payoutId,
		long receiptId,
		long managerId,
		long amount
) {
}
