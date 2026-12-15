package com.example.insurancesystem.manager;

import com.example.insurancesystem.approval.request.ApprovalType;
import lombok.Getter;

@Getter
public enum ManagerTitle {
	UNASSIGNED("미발령"),
	CLAIMS_ADJUSTER("보상 담당자"),
	CLAIMS_TEAM_LEADER("보상팀장"),
	CLAIMS_MANAGER("보상부서장"),
	PAYOUT_AUTHORIZER("보험금 지급 승인권자"),
	COMPLIANCE_AUDITOR("준법·감사 담당자"),
	SYSTEM_ADMIN("시스템관리자");

	private final String displayName;

	ManagerTitle(String displayName) {
		this.displayName = displayName;
	}

	public boolean canRead(ApprovalType approvalType) {
		return this != UNASSIGNED && this != SYSTEM_ADMIN;
	}

	public boolean canApprove(ApprovalType approvalType) {
		return switch (this) {
			case CLAIMS_TEAM_LEADER,
				 CLAIMS_MANAGER,
				 PAYOUT_AUTHORIZER -> true;
			case CLAIMS_ADJUSTER,
				 COMPLIANCE_AUDITOR,
				 SYSTEM_ADMIN,
				 UNASSIGNED -> false;
		};
	}
}
