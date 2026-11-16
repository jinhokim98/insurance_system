package com.example.insurancesystem.approval;

import com.example.insurancesystem.manager.ManagerTitle;

import java.util.List;

public record ApprovalRequirement(
		boolean required,
		List<ManagerTitle> requiredTitles
) {
}
