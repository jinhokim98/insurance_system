package com.example.insurancesystem.manager;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Manager {
	private long id;
	private String department;
	private ManagerTitle title;
	private ManagerClearanceLevel clearanceLevel;

	public Manager(long id, String department, ManagerTitle title) {
		this(id, department, title, ManagerClearanceLevel.GRADE_3);
	}

	public Manager(long id, String department) {
		this(id, department, ManagerTitle.CLAIMS_ADJUSTER);
	}
}
