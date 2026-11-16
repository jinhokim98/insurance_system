package com.example.insurancesystem.manager;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Manager {
	private long id;
	private String department;
	private ManagerTitle title;

	public Manager(long id, String department) {
		this(id, department, ManagerTitle.CLAIMS_ADJUSTER);
	}
}
