package com.example.insurancesystem.review;

import java.util.Optional;

public interface ReviewService {
	void approve(long receiptId, long managerId, long approvedAmount, String reason);

	void reject(long receiptId, long managerId, String reason);

	Optional<ClaimReview> findByCustomer(long customerId, long receiptId);
}
