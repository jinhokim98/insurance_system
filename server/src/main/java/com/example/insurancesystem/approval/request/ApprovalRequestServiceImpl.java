package com.example.insurancesystem.approval.request;

import com.example.insurancesystem.approval.line.ApprovalLineRepository;
import com.example.insurancesystem.approval.line.ApprovalLine;
import com.example.insurancesystem.approval.policy.ApprovalPolicy;
import com.example.insurancesystem.approval.policy.ApprovalRequirement;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.manager.ManagerTitle;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.review.ClaimReview;
import com.example.insurancesystem.review.ReviewDecision;
import com.example.insurancesystem.review.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ApprovalRequestServiceImpl implements ApprovalRequestService {

	private final ManagerRepository managerRepository;
	private final ReceiptRepository receiptRepository;
	private final ReviewRepository reviewRepository;
	private final ApprovalRequestRepository approvalRequestRepository;
	private final ApprovalLineRepository approvalLineRepository;
	private final ApprovalPolicy approvalPolicy;

	public ApprovalRequestServiceImpl(
			ManagerRepository managerRepository,
			ReceiptRepository receiptRepository,
			ReviewRepository reviewRepository,
			ApprovalRequestRepository approvalRequestRepository,
			ApprovalLineRepository approvalLineRepository,
			ApprovalPolicy approvalPolicy
	) {
		this.managerRepository = managerRepository;
		this.receiptRepository = receiptRepository;
		this.reviewRepository = reviewRepository;
		this.approvalRequestRepository = approvalRequestRepository;
		this.approvalLineRepository = approvalLineRepository;
		this.approvalPolicy = approvalPolicy;
	}

	@Override
	public ApprovalRequest createPayoutApproval(long receiptId, long managerId) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"ID가 유효하지 않습니다."
			);
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"매니저를 찾을 수 없습니다."
				));

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"담당자에게 배정된 접수를 찾을 수 없습니다."
				));

		ClaimReview claimReview = reviewRepository.findByReceiptId(receiptId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"심사 결과를 찾을 수 없습니다."
				));

		if (claimReview.getDecision() != ReviewDecision.APPROVED) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"승인된 심사만 결재를 요청할 수 있습니다."
			);
		}

		Long approvedAmount = claimReview.getApprovedAmount();
		if (approvedAmount == null || approvedAmount <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"승인 금액이 유효하지 않습니다."
			);
		}

		ApprovalType approvalType = ApprovalType.PAYOUT;
		if (approvalRequestRepository.findByReceiptIdAndType(receiptId, approvalType).isPresent()) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"이미 결재 요청이 존재합니다."
			);
		}

		ApprovalRequirement requirement = approvalPolicy.determine(approvedAmount);
		if (!requirement.required()) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"결재가 필요하지 않은 지급 건입니다."
			);
		}

		ApprovalRequest approvalRequest = approvalRequestRepository.create(
				receiptId,
				manager.getId(),
				approvalType,
				approvedAmount
		);

		int stepOrder = 1;
		for (ManagerTitle title : requirement.requiredTitles()) {
			Manager approver = managerRepository.findByTitle(title)
					.orElseThrow(() -> new ResponseStatusException(
							HttpStatus.CONFLICT,
							"결재자를 찾을 수 없습니다."
					));

			approvalLineRepository.create(
					approvalRequest.getId(),
					approver.getId(),
					stepOrder++
			);
		}

		return approvalRequest;
	}

	@Override
	public ApprovalRequest getApprovalRequest(long approvalRequestId) {
		if (approvalRequestId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "결재 요청 ID가 유효하지 않습니다.");
		}

		return approvalRequestRepository.findById(approvalRequestId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"결재 요청을 찾을 수 없습니다."
				));
	}

	@Override
	public ApprovalRequestDetail getApprovalRequestDetail(long managerId, long approvalRequestId) {
		if (managerId <= 0 || approvalRequestId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID가 유효하지 않습니다.");
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "매니저를 찾을 수 없습니다."));
		ApprovalRequest approvalRequest = getApprovalRequest(approvalRequestId);
		List<ApprovalLine> approvalLines = approvalLineRepository.findByApprovalRequestId(approvalRequestId);
		boolean assignedToManager = approvalLines.stream().anyMatch(line -> line.getManagerId() == managerId);
		boolean requestedByManager = approvalRequest.getRequestedByManagerId() == managerId;
		boolean auditor = manager.getTitle() == ManagerTitle.COMPLIANCE_AUDITOR;
		if (!manager.getTitle().canRead(ApprovalType.PAYOUT)
				|| (!assignedToManager && !requestedByManager && !auditor)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "결재 문서를 조회할 권한이 없습니다.");
		}

		Receipt receipt = receiptRepository.findById(approvalRequest.getReceiptId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"접수 정보를 찾을 수 없습니다."
				));

		ClaimReview review = reviewRepository.findByReceiptId(approvalRequest.getReceiptId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"심사 결과를 찾을 수 없습니다."
				));

		return new ApprovalRequestDetail(
				approvalRequest,
				receipt,
				review,
				approvalLines
		);
	}

	@Override
	public List<ApprovalRequest> findByManagerId(long managerId) {
		if (managerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "매니저 ID가 유효하지 않습니다.");
		}

		managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"매니저를 찾을 수 없습니다."
				));
		Manager manager = managerRepository.findById(managerId).orElseThrow();
		if (!manager.getTitle().canApprove(ApprovalType.PAYOUT)) {
			return List.of();
		}

		return approvalRequestRepository.findByRequestedByManagerId(managerId);
	}
}
