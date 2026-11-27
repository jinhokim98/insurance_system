package com.example.insurancesystem.approval.line;

import java.util.List;
import java.util.Optional;

public interface ApprovalLineRepository {
	Optional<ApprovalLine> findById(long id);

	ApprovalLine create(long approvalRequestId, long managerId, int stepOrder);

	List<ApprovalLine> findByApprovalRequestId(long approvalRequestId);

	List<ApprovalLine> findByManagerIdAndStatus(
			long managerId,
			ApprovalLineStatus status
	);

	int updateStatus(
			long approvalLineId,
			ApprovalLineStatus currentStatus,
			ApprovalLineStatus nextStatus,
			String comment
	);
}
