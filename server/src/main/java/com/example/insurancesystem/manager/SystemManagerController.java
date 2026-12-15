package com.example.insurancesystem.manager;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(SystemManagerController.PATH)
public class SystemManagerController {
	public static final String PATH = "/api/system/managers";
	private static final int PAGE_SIZE = 50;

	private final ManagerRepository managerRepository;

	public SystemManagerController(ManagerRepository managerRepository) {
		this.managerRepository = managerRepository;
	}

	@GetMapping
	public ManagerPage findManagers(@RequestParam(name = "afterId", defaultValue = "0") long afterId) {
		if (afterId < 0) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_FORMAT);
		}
		List<Manager> managers = managerRepository.findPage(afterId, PAGE_SIZE + 1);
		boolean hasNext = managers.size() > PAGE_SIZE;
		List<ManagerRow> rows = managers.stream().limit(PAGE_SIZE).map(ManagerRow::from).toList();
		return new ManagerPage(rows, hasNext ? rows.getLast().id() : null);
	}

	@PatchMapping("/{managerId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void updateManager(@PathVariable("managerId") long managerId, @RequestBody AssignmentUpdate update) {
		if (managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_MANAGER_ID);
		}
		String department = update.department() == null ? "" : update.department().strip();
		if (department.isEmpty() || department.codePointCount(0, department.length()) > 100
				|| update.clearanceLevel() == null || update.title() == null) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_FORMAT);
		}
		if (!managerRepository.updateAssignment(managerId, department, update.clearanceLevel(), update.title())) {
			throw new InsuranceException(ErrorCode.MANAGER_NOT_FOUND);
		}
	}

	public record AssignmentUpdate(String department, ManagerClearanceLevel clearanceLevel, ManagerTitle title) {}

	public record ManagerPage(List<ManagerRow> managers, Long nextAfterId) {}

	public record ManagerRow(long id, String department, ManagerTitle title, ManagerClearanceLevel clearanceLevel) {
		static ManagerRow from(Manager manager) {
			return new ManagerRow(manager.getId(), manager.getDepartment(),
					manager.getTitle(), manager.getClearanceLevel());
		}
	}
}
