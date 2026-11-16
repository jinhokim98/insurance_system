package com.example.insurancesystem.approval.policy;

import com.example.insurancesystem.manager.ManagerTitle;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApprovalPolicyImpl implements ApprovalPolicy {
	@Override
	public ApprovalRequirement determine(long approvedAmount) {
		if (approvedAmount <= 1_000_000L) {
			return new ApprovalRequirement(false, List.of());
		}

		if (approvedAmount <= 10_000_000L) {
			return new ApprovalRequirement(
					true,
					List.of(ManagerTitle.CLAIMS_TEAM_LEADER)
			);
		}

		return new ApprovalRequirement(
				true,
				List.of(
						ManagerTitle.CLAIMS_TEAM_LEADER,
						ManagerTitle.CLAIMS_MANAGER
				)
		);
	}
}
