package com.example.insurancesystem.approval.request;

import com.example.insurancesystem.approval.line.ApprovalLineRepository;
import com.example.insurancesystem.approval.line.ApprovalLine;
import com.example.insurancesystem.approval.policy.ApprovalPolicy;
import com.example.insurancesystem.approval.policy.ApprovalRequirement;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.manager.ManagerTitle;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.review.ClaimReview;
import com.example.insurancesystem.review.ReviewDecision;
import com.example.insurancesystem.review.ReviewRepository;
import org.springframework.stereotype.Service;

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
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.RECEIPT_NOT_FOUND));

		ClaimReview claimReview = reviewRepository.findByReceiptId(receiptId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.CLAIM_REVIEW_NOT_FOUND));

		if (claimReview.getDecision() != ReviewDecision.APPROVED) {
			throw new InsuranceException(ErrorCode.REVIEW_NOT_APPROVED);
		}

		Long approvedAmount = claimReview.getApprovedAmount();
		if (approvedAmount == null || approvedAmount <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_APPROVED_AMOUNT);
		}

		ApprovalType approvalType = ApprovalType.PAYOUT;
		if (approvalRequestRepository.findByReceiptIdAndType(receiptId, approvalType).isPresent()) {
			throw new InsuranceException(ErrorCode.APPROVAL_REQUEST_ALREADY_EXISTS);
		}

		ApprovalRequirement requirement = approvalPolicy.determine(approvedAmount);
		if (!requirement.required()) {
			throw new InsuranceException(ErrorCode.APPROVAL_NOT_REQUIRED);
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
					.orElseThrow(() -> new InsuranceException(ErrorCode.APPROVER_NOT_FOUND));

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
			throw new InsuranceException(ErrorCode.INVALID_APPROVAL_REQUEST_ID);
		}

		return approvalRequestRepository.findById(approvalRequestId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.APPROVAL_REQUEST_NOT_FOUND));
	}

	@Override
	public ApprovalRequestDetail getApprovalRequestDetail(long managerId, long approvalRequestId) {
		if (managerId <= 0 || approvalRequestId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));
		ApprovalRequest approvalRequest = getApprovalRequest(approvalRequestId);
		List<ApprovalLine> approvalLines = approvalLineRepository.findByApprovalRequestId(approvalRequestId);
		boolean assignedToManager = approvalLines.stream().anyMatch(line -> line.getManagerId() == managerId);
		boolean requestedByManager = approvalRequest.getRequestedByManagerId() == managerId;
		boolean auditor = manager.getTitle() == ManagerTitle.COMPLIANCE_AUDITOR;
		if (!manager.getTitle().canRead(ApprovalType.PAYOUT)
				|| (!assignedToManager && !requestedByManager && !auditor)) {
			throw new InsuranceException(ErrorCode.APPROVAL_DOCUMENT_ACCESS_DENIED);
		}

		Receipt receipt = receiptRepository.findById(approvalRequest.getReceiptId())
				.orElseThrow(() -> new InsuranceException(ErrorCode.RECEIPT_NOT_FOUND));

		ClaimReview review = reviewRepository.findByReceiptId(approvalRequest.getReceiptId())
				.orElseThrow(() -> new InsuranceException(ErrorCode.CLAIM_REVIEW_NOT_FOUND));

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
			throw new InsuranceException(ErrorCode.INVALID_MANAGER_ID);
		}

		Manager manager = managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));
		if (!manager.getTitle().canApprove(ApprovalType.PAYOUT)) {
			return List.of();
		}

		return approvalRequestRepository.findByRequestedByManagerId(managerId);
	}
}
