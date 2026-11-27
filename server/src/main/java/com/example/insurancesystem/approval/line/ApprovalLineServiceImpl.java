package com.example.insurancesystem.approval.line;

import com.example.insurancesystem.approval.request.ApprovalRequest;
import com.example.insurancesystem.approval.request.ApprovalRequestRepository;
import com.example.insurancesystem.approval.request.ApprovalRequestStatus;
import com.example.insurancesystem.approval.request.ApprovalType;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.stereotype.Service;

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
			throw new InsuranceException(ErrorCode.REJECTION_COMMENT_REQUIRED);
		}

		return process(approvalLineId, managerId, ApprovalLineStatus.REJECTED, comment);
	}

	@Override
	public List<ApprovalLine> findPendingByManagerId(long managerId) {
		if (managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_MANAGER_ID);
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));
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
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));
		ApprovalLine line = approvalLineRepository.findById(approvalLineId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.APPROVAL_LINE_NOT_FOUND));

		if (line.getManagerId() != manager.getId()
				|| !manager.getTitle().canApprove(ApprovalType.PAYOUT)) {
			throw new InsuranceException(ErrorCode.APPROVAL_ACCESS_DENIED);
		}

		ApprovalRequest request = approvalRequestRepository.findById(line.getApprovalRequestId())
				.orElseThrow(() -> new InsuranceException(ErrorCode.APPROVAL_REQUEST_NOT_FOUND));

		if (request.getStatus() != ApprovalRequestStatus.PENDING) {
			throw new InsuranceException(ErrorCode.APPROVAL_REQUEST_CLOSED);
		}

		List<ApprovalLine> lines = approvalLineRepository.findByApprovalRequestId(request.getId());
		boolean previousLinesApproved = lines.stream()
				.filter(previous -> previous.getStepOrder() < line.getStepOrder())
				.allMatch(previous -> previous.getStatus() == ApprovalLineStatus.APPROVED);

		if (!previousLinesApproved) {
			throw new InsuranceException(ErrorCode.PREVIOUS_APPROVAL_NOT_COMPLETED);
		}

		int updated = approvalLineRepository.updateStatus(
				line.getId(), ApprovalLineStatus.PENDING, nextStatus, comment
		);
		
		if (updated != 1) {
			throw new InsuranceException(ErrorCode.APPROVAL_LINE_CONCURRENT_MODIFICATION);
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

		return approvalLineRepository.findById(line.getId())
				.orElseThrow(() -> new IllegalStateException("처리한 결재선을 찾을 수 없습니다."));
	}
}
