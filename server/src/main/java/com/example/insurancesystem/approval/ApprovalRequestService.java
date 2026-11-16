package com.example.insurancesystem.approval;

import java.util.List;

public interface ApprovalRequestService {
	ApprovalRequest createPayoutApproval(
			long receiptId,
			long managerId
	);

	ApprovalRequest getApprovalRequest(long approvalRequestId);

	List<ApprovalRequest> findByMangerId(long managerId);
}
