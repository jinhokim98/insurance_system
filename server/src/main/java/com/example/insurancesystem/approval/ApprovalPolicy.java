package com.example.insurancesystem.approval;

public interface ApprovalPolicy {

	ApprovalRequirement determine(long approvedAmount);
}
