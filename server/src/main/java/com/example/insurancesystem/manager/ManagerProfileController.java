package com.example.insurancesystem.manager;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ManagerProfileController {
	private final ManagerRepository managerRepository;

	public ManagerProfileController(ManagerRepository managerRepository) {
		this.managerRepository = managerRepository;
	}

	@GetMapping("/api/managers/{managerId}/profile")
	public ManagerProfile getProfile(@PathVariable("managerId") long managerId) {
		if (managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_MANAGER_ID);
		}
		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));
		return new ManagerProfile(manager.getTitle().getDisplayName(), manager.getClearanceLevel());
	}

	public record ManagerProfile(String title, ManagerClearanceLevel clearanceLevel) {}
}
