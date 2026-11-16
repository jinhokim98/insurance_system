package com.example.insurancesystem.approval.line;

public interface ApprovalLineService {

	ApprovalLine approve(long approvalLineId, long managerId, String comment);

	ApprovalLine reject(long approvalLineId, long managerId, String comment);
}
