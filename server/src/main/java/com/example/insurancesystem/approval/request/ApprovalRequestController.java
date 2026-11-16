package com.example.insurancesystem.approval.request;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApprovalRequestController {
	private final ApprovalRequestService approvalRequestService;

	public ApprovalRequestController(ApprovalRequestService approvalRequestService) {
		this.approvalRequestService = approvalRequestService;
	}

	@PostMapping("/managers/{managerId}/receipts/{receiptId}/approval-requests")
	public ResponseEntity<ApprovalRequest> createPayoutApproval(
			@PathVariable long managerId,
			@PathVariable long receiptId
	) {
		return ResponseEntity.ok(
				approvalRequestService.createPayoutApproval(receiptId, managerId)
		);
	}

	@GetMapping("/managers/{managerId}/approval-requests/{approvalRequestId}")
	public ResponseEntity<ApprovalRequestDetail> getApprovalRequest(
			@PathVariable long managerId,
			@PathVariable long approvalRequestId
	) {
		return ResponseEntity.ok(approvalRequestService.getApprovalRequestDetail(managerId, approvalRequestId));
	}

	@GetMapping("/managers/{managerId}/approval-requests")
	public ResponseEntity<List<ApprovalRequest>> findByManagerId(
			@PathVariable long managerId
	) {
		return ResponseEntity.ok(approvalRequestService.findByManagerId(managerId));
	}
}
