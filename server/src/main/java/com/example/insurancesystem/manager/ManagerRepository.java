package com.example.insurancesystem.manager;

import java.util.List;
import java.util.Optional;

public interface ManagerRepository {
	Optional<Manager> findById(long managerId);

	Optional<Manager> findByTitle(ManagerTitle title);

	Manager createManager(String department, ManagerTitle title);

	Optional<Manager> findSpareMember();

	List<Manager> findPage(long afterId, int limit);

	boolean updateAssignment(long managerId, String department, ManagerClearanceLevel clearanceLevel, ManagerTitle title);
}
