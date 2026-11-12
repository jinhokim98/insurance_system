package com.example.insurancesystem.review;

import java.util.Optional;

public interface ReviewRepository {
	Optional<ClaimReview> findByReceiptId(long receiptId);

	Optional<ClaimReview> findByReceiptIdAndCustomerId(long receiptId, long customerId);

	ClaimReview create(long receiptId, long managerId, ReviewDecision decision,
	                   Long approvedAmount, String reason);
}
