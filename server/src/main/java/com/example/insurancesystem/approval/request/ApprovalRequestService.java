package com.example.insurancesystem.approval.request;

import java.util.List;

public interface ApprovalRequestService {
	ApprovalRequest createPayoutApproval(
			long receiptId,
			long managerId
	);

	ApprovalRequest getApprovalRequest(long approvalRequestId);

	ApprovalRequestDetail getApprovalRequestDetail(long approvalRequestId);

	List<ApprovalRequest> findByManagerId(long managerId);
}
