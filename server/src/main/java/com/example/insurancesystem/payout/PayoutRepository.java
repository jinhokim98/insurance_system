package com.example.insurancesystem.payout;

import java.util.Optional;

public interface PayoutRepository {
	Optional<Payout> findByReceiptId(long receiptId);

	Payout create(long receiptId, long amount);
}
