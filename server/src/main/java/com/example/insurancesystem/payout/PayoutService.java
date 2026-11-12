package com.example.insurancesystem.payout;

public interface PayoutService {
	Payout payout(long receiptId, long managerId);
}
