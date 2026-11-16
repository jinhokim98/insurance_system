package com.example.insurancesystem.approval.policy;

import com.example.insurancesystem.manager.ManagerTitle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DefaultApprovalPolicyTest {
	private final ApprovalPolicy approvalPolicy = new ApprovalPolicyImpl();

	@Test
	@DisplayName("승인 금액이 100만 원 이하이면 결재가 필요하지 않다")
	void approvalIsNotRequiredWhenAmountIsAtMostOneMillion() {
		// given
		long approvedAmount = 1_000_000L;

		// when
		ApprovalRequirement requirement = approvalPolicy.determine(approvedAmount);

		// then
		assertThat(requirement.required()).isFalse();
		assertThat(requirement.requiredTitles()).isEmpty();
	}

	@Test
	@DisplayName("승인 금액이 100만 원을 초과하면 보상팀장 결재가 필요하다")
	void teamLeaderApprovalIsRequiredWhenAmountExceedsOneMillion() {
		// given
		long approvedAmount = 1_000_001L;

		// when
		ApprovalRequirement requirement = approvalPolicy.determine(approvedAmount);

		// then
		assertThat(requirement.required()).isTrue();
		assertThat(requirement.requiredTitles())
				.containsExactly(ManagerTitle.CLAIMS_TEAM_LEADER);
	}

	@Test
	@DisplayName("승인 금액이 1,000만 원 이하이면 보상팀장 결재만 필요하다")
	void onlyTeamLeaderApprovalIsRequiredWhenAmountIsAtMostTenMillion() {
		// given
		long approvedAmount = 10_000_000L;

		// when
		ApprovalRequirement requirement = approvalPolicy.determine(approvedAmount);

		// then
		assertThat(requirement.required()).isTrue();
		assertThat(requirement.requiredTitles())
				.containsExactly(ManagerTitle.CLAIMS_TEAM_LEADER);
	}

	@Test
	@DisplayName("승인 금액이 1,000만 원을 초과하면 보상팀장과 보상부서장 결재가 필요하다")
	void teamLeaderAndClaimsManagerApprovalAreRequiredWhenAmountExceedsTenMillion() {
		// given
		long approvedAmount = 10_000_001L;

		// when
		ApprovalRequirement requirement = approvalPolicy.determine(approvedAmount);

		// then
		assertThat(requirement.required()).isTrue();
		assertThat(requirement.requiredTitles()).containsExactly(
				ManagerTitle.CLAIMS_TEAM_LEADER,
				ManagerTitle.CLAIMS_MANAGER
		);
	}

	@Test
	@DisplayName("결재가 필요하지 않은 경우 결재 직함 목록은 변경할 수 없는 빈 목록이다")
	void requiredTitlesAreEmptyWhenApprovalIsNotRequired() {
		// given
		long approvedAmount = 500_000L;

		// when
		List<ManagerTitle> requiredTitles =
				approvalPolicy.determine(approvedAmount).requiredTitles();

		// then
		assertThat(requiredTitles).isEmpty();
		assertThatThrownBy(() -> requiredTitles.add(ManagerTitle.CLAIMS_MANAGER))
				.isInstanceOf(UnsupportedOperationException.class);
	}
}
