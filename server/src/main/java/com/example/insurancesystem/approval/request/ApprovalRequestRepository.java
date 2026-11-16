package com.example.insurancesystem.approval.request;

import java.util.List;
import java.util.Optional;

public interface ApprovalRequestRepository {
	Optional<ApprovalRequest> findById(long approvalRequestId);

	Optional<ApprovalRequest> findByReceiptIdAndType(long receiptId, ApprovalType approvalType);

	List<ApprovalRequest> findByRequestedByManagerId(long managerId);

	ApprovalRequest create(
			long receiptId,
			long requestedByManagerId,
			ApprovalType approvalType,
			long amount
	);

	int updateStatus(
			long approvalRequestId,
			ApprovalRequestStatus status,
			java.time.LocalDateTime completedAt
	);
}
