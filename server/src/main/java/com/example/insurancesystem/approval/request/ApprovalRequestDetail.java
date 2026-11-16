package com.example.insurancesystem.approval.request;

import com.example.insurancesystem.approval.line.ApprovalLine;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.review.ClaimReview;

import java.util.List;

public record ApprovalRequestDetail(
		ApprovalRequest approvalRequest,
		Receipt receipt,
		ClaimReview review,
		List<ApprovalLine> approvalLines
) {
}
