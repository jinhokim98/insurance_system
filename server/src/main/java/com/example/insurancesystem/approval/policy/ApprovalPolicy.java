package com.example.insurancesystem.approval.policy;

public interface ApprovalPolicy {

	ApprovalRequirement determine(long approvedAmount);
}
