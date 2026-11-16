package com.example.insurancesystem.approval.line;

import com.example.insurancesystem.approval.request.ApprovalRequest;
import com.example.insurancesystem.approval.request.ApprovalRequestRepository;
import com.example.insurancesystem.approval.request.ApprovalRequestStatus;
import com.example.insurancesystem.approval.request.ApprovalType;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ApprovalLineServiceImpl implements ApprovalLineService {
	private final ApprovalLineRepository approvalLineRepository;
	private final ApprovalRequestRepository approvalRequestRepository;
	private final ManagerRepository managerRepository;

	public ApprovalLineServiceImpl(
			ApprovalLineRepository approvalLineRepository,
			ApprovalRequestRepository approvalRequestRepository,
			ManagerRepository managerRepository
	) {
		this.approvalLineRepository = approvalLineRepository;
		this.approvalRequestRepository = approvalRequestRepository;
		this.managerRepository = managerRepository;
	}

	@Override
	public ApprovalLine approve(long approvalLineId, long managerId, String comment) {
		return process(approvalLineId, managerId, ApprovalLineStatus.APPROVED, comment);
	}

	@Override
	public ApprovalLine reject(long approvalLineId, long managerId, String comment) {
		if (comment == null || comment.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "반려 사유는 필수입니다.");
		}

		return process(approvalLineId, managerId, ApprovalLineStatus.REJECTED, comment);
	}

	@Override
	public List<ApprovalLine> findPendingByManagerId(long managerId) {
		if (managerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "매니저 ID가 유효하지 않습니다.");
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"매니저를 찾을 수 없습니다."
				));
		if (!manager.getTitle().canApprove(ApprovalType.PAYOUT)) {
			return List.of();
		}

		return approvalLineRepository.findByManagerIdAndStatus(
				managerId,
				ApprovalLineStatus.PENDING
		);
	}

	private ApprovalLine process(
			long approvalLineId,
			long managerId,
			ApprovalLineStatus nextStatus,
			String comment
	) {
		if (approvalLineId <= 0 || managerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID가 유효하지 않습니다.");
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "매니저를 찾을 수 없습니다."));
		ApprovalLine line = approvalLineRepository.findById(approvalLineId);

		if (line.getManagerId() != manager.getId()
				|| !manager.getTitle().canApprove(ApprovalType.PAYOUT)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "결재 권한이 없습니다.");
		}

		ApprovalRequest request = approvalRequestRepository.findById(line.getApprovalRequestId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "결재 요청을 찾을 수 없습니다."));

		if (request.getStatus() != ApprovalRequestStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 종료된 결재 요청입니다.");
		}

		List<ApprovalLine> lines = approvalLineRepository.findByApprovalRequestId(request.getId());
		boolean previousLinesApproved = lines.stream()
				.filter(previous -> previous.getStepOrder() < line.getStepOrder())
				.allMatch(previous -> previous.getStatus() == ApprovalLineStatus.APPROVED);

		if (!previousLinesApproved) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이전 결재가 완료되지 않았습니다.");
		}

		int updated = approvalLineRepository.updateStatus(
				line.getId(), ApprovalLineStatus.PENDING, nextStatus, comment
		);
		
		if (updated != 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "결재선 상태가 변경되었습니다.");
		}

		if (nextStatus == ApprovalLineStatus.REJECTED) {
			approvalRequestRepository.updateStatus(request.getId(), ApprovalRequestStatus.REJECTED, LocalDateTime.now());
		} else {
			List<ApprovalLine> updatedLines = approvalLineRepository.findByApprovalRequestId(request.getId());
			boolean allLinesApproved = updatedLines.stream()
					.allMatch(approvalLine -> approvalLine.getStatus() == ApprovalLineStatus.APPROVED);
			if (allLinesApproved) {
				approvalRequestRepository.updateStatus(request.getId(), ApprovalRequestStatus.APPROVED, LocalDateTime.now());
			}
		}

		return approvalLineRepository.findById(line.getId());
	}
}
