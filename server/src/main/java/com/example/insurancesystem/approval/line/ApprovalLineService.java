package com.example.insurancesystem.approval.line;

import java.util.List;

public interface ApprovalLineService {

	ApprovalLine approve(long approvalLineId, long managerId, String comment);

	ApprovalLine reject(long approvalLineId, long managerId, String comment);

	List<ApprovalLine> findPendingByManagerId(long managerId);
}
