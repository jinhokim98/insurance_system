package com.example.insurancesystem.receipt;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.review.ClaimReview;
import com.example.insurancesystem.review.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers/{customerId}/receipts")
public class CustomerReceiptController {
	private final ReviewService reviewService;

	public CustomerReceiptController(ReviewService reviewService) {
		this.reviewService = reviewService;
	}

	@GetMapping("/{receiptId}/review-result")
	public ResponseEntity<ClaimReview> getReviewResult(
			@PathVariable("customerId") long customerId,
			@PathVariable("receiptId") long receiptId
	) {
		ClaimReview review = reviewService.findByCustomer(customerId, receiptId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.CLAIM_REVIEW_NOT_FOUND));
		return ResponseEntity.ok(review);
	}
}
