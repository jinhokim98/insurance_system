package com.example.insurancesystem.manager;

import com.example.insurancesystem.approval.request.ApprovalType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ManagerTitleTest {
	@Test
	@DisplayName("업무 직함이 부여된 매니저는 지급 결재 문서를 조회할 수 있다")
	void assignedTitlesCanReadPayoutApproval() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean adjusterCanRead = ManagerTitle.CLAIMS_ADJUSTER.canRead(approvalType);
		boolean teamLeaderCanRead = ManagerTitle.CLAIMS_TEAM_LEADER.canRead(approvalType);
		boolean claimsManagerCanRead = ManagerTitle.CLAIMS_MANAGER.canRead(approvalType);
		boolean payoutAuthorizerCanRead = ManagerTitle.PAYOUT_AUTHORIZER.canRead(approvalType);
		boolean auditorCanRead = ManagerTitle.COMPLIANCE_AUDITOR.canRead(approvalType);

		// then
		assertThat(adjusterCanRead).isTrue();
		assertThat(teamLeaderCanRead).isTrue();
		assertThat(claimsManagerCanRead).isTrue();
		assertThat(payoutAuthorizerCanRead).isTrue();
		assertThat(auditorCanRead).isTrue();
	}

	@Test
	@DisplayName("미발령 매니저는 지급 결재 문서를 조회할 수 없다")
	void unassignedManagerCannotReadPayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canRead = ManagerTitle.UNASSIGNED.canRead(approvalType);

		// then
		assertThat(canRead).isFalse();
	}

	@Test
	@DisplayName("보상팀장은 지급 결재 문서를 결재할 수 있다")
	void claimsTeamLeaderCanApprovePayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canApprove = ManagerTitle.CLAIMS_TEAM_LEADER.canApprove(approvalType);

		// then
		assertThat(canApprove).isTrue();
	}

	@Test
	@DisplayName("보상부서장은 지급 결재 문서를 결재할 수 있다")
	void claimsManagerCanApprovePayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canApprove = ManagerTitle.CLAIMS_MANAGER.canApprove(approvalType);

		// then
		assertThat(canApprove).isTrue();
	}

	@Test
	@DisplayName("보험금 지급 승인권자는 지급 결재 문서를 결재할 수 있다")
	void payoutAuthorizerCanApprovePayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canApprove = ManagerTitle.PAYOUT_AUTHORIZER.canApprove(approvalType);

		// then
		assertThat(canApprove).isTrue();
	}

	@Test
	@DisplayName("보상 담당자는 지급 결재 문서를 결재할 수 없다")
	void claimsAdjusterCannotApprovePayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canApprove = ManagerTitle.CLAIMS_ADJUSTER.canApprove(approvalType);

		// then
		assertThat(canApprove).isFalse();
	}

	@Test
	@DisplayName("준법 감사 담당자는 지급 결재 문서를 결재할 수 없다")
	void complianceAuditorCannotApprovePayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canApprove = ManagerTitle.COMPLIANCE_AUDITOR.canApprove(approvalType);

		// then
		assertThat(canApprove).isFalse();
	}

	@Test
	@DisplayName("미발령 매니저는 지급 결재 문서를 결재할 수 없다")
	void unassignedManagerCannotApprovePayout() {
		// given
		ApprovalType approvalType = ApprovalType.PAYOUT;

		// when
		boolean canApprove = ManagerTitle.UNASSIGNED.canApprove(approvalType);

		// then
		assertThat(canApprove).isFalse();
	}
}
