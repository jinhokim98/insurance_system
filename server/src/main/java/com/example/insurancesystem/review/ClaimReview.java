package com.example.insurancesystem.review;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ClaimReview {
	private long id;
	private long receiptId;
	private long managerId;
	private ReviewDecision decision;
	private Long approvedAmount;
	private String reason;
	private LocalDateTime reviewedAt;
}
