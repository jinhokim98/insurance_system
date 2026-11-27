package com.example.insurancesystem.approval.line;

import com.example.insurancesystem.approval.request.ApprovalRequest;
import com.example.insurancesystem.approval.request.ApprovalRequestRepository;
import com.example.insurancesystem.approval.request.ApprovalRequestStatus;
import com.example.insurancesystem.approval.request.ApprovalType;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.manager.ManagerTitle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

class ApprovalLineServiceTest {
	@Mock
	private ApprovalLineRepository approvalLineRepository;

	@Mock
	private ApprovalRequestRepository approvalRequestRepository;

	@Mock
	private ManagerRepository managerRepository;

	private ApprovalLineService service;
	private Manager approver;
	private ApprovalRequest request;
	private ApprovalLine pendingLine;

	@BeforeEach
	void setUp() {
		MockitoAnnotations.openMocks(this);
		service = new ApprovalLineServiceImpl(
				approvalLineRepository,
				approvalRequestRepository,
				managerRepository
		);

		approver = new Manager(2L, "자동차 보상팀", ManagerTitle.CLAIMS_TEAM_LEADER);
		request = new ApprovalRequest(
				10L,
				100L,
				1L,
				ApprovalType.PAYOUT,
				3_000_000L,
				ApprovalRequestStatus.PENDING,
				LocalDateTime.now(),
				null
		);
		pendingLine = new ApprovalLine(
				20L,
				10L,
				2L,
				1,
				ApprovalLineStatus.PENDING,
				null,
				null
		);
	}

	@Test
	@DisplayName("현재 결재자가 결재선을 승인하면 승인 상태로 변경한다")
	void approvePendingLine() {
		// given
		ApprovalLine approvedLine = new ApprovalLine(
				20L, 10L, 2L, 1,
				ApprovalLineStatus.APPROVED,
				"승인합니다.", LocalDateTime.now()
		);
		when(managerRepository.findById(2L)).thenReturn(Optional.of(approver));
		when(approvalLineRepository.findById(20L)).thenReturn(Optional.of(pendingLine), Optional.of(approvedLine));
		when(approvalRequestRepository.findById(10L)).thenReturn(Optional.of(request));
		when(approvalLineRepository.findByApprovalRequestId(10L))
				.thenReturn(List.of(pendingLine), List.of(approvedLine));
		when(approvalLineRepository.updateStatus(
				20L, ApprovalLineStatus.PENDING, ApprovalLineStatus.APPROVED, "승인합니다."
		)).thenReturn(1);

		// when
		ApprovalLine result = service.approve(20L, 2L, "승인합니다.");

		// then
		assertThat(result.getStatus()).isEqualTo(ApprovalLineStatus.APPROVED);
		verify(approvalLineRepository).updateStatus(
				20L, ApprovalLineStatus.PENDING, ApprovalLineStatus.APPROVED, "승인합니다."
		);
		ArgumentCaptor<LocalDateTime> approvedAt = ArgumentCaptor.forClass(LocalDateTime.class);
		verify(approvalRequestRepository).updateStatus(
				eq(10L), eq(ApprovalRequestStatus.APPROVED), approvedAt.capture()
		);
		assertThat(approvedAt.getValue()).isNotNull();
	}

	@Test
	@DisplayName("현재 결재자가 결재선을 반려하면 결재 요청도 반려 상태가 된다")
	void rejectPendingLine() {
		// given
		ApprovalLine rejectedLine = new ApprovalLine(
				20L, 10L, 2L, 1,
				ApprovalLineStatus.REJECTED,
				"증빙 자료가 부족합니다.", LocalDateTime.now()
		);
		when(managerRepository.findById(2L)).thenReturn(Optional.of(approver));
		when(approvalLineRepository.findById(20L)).thenReturn(Optional.of(pendingLine), Optional.of(rejectedLine));
		when(approvalRequestRepository.findById(10L)).thenReturn(Optional.of(request));
		when(approvalLineRepository.findByApprovalRequestId(10L)).thenReturn(List.of(pendingLine));
		when(approvalLineRepository.updateStatus(
				20L, ApprovalLineStatus.PENDING, ApprovalLineStatus.REJECTED, "증빙 자료가 부족합니다."
		)).thenReturn(1);

		// when
		ApprovalLine result = service.reject(20L, 2L, "증빙 자료가 부족합니다.");

		// then
		assertThat(result.getStatus()).isEqualTo(ApprovalLineStatus.REJECTED);
		ArgumentCaptor<LocalDateTime> rejectedAt = ArgumentCaptor.forClass(LocalDateTime.class);
		verify(approvalRequestRepository).updateStatus(
				eq(10L), eq(ApprovalRequestStatus.REJECTED), rejectedAt.capture()
		);
		assertThat(rejectedAt.getValue()).isNotNull();
	}

	@Test
	@DisplayName("결재선 담당자가 아닌 매니저는 승인할 수 없다")
	void cannotApproveLineAssignedToAnotherManager() {
		// given
		Manager anotherManager = new Manager(3L, "자동차 보상팀", ManagerTitle.CLAIMS_TEAM_LEADER);
		when(managerRepository.findById(3L)).thenReturn(Optional.of(anotherManager));
		when(approvalLineRepository.findById(20L)).thenReturn(Optional.of(pendingLine));

		// when & then
		assertThatThrownBy(() -> service.approve(20L, 3L, "승인"))
				.isInstanceOf(InsuranceException.class)
				.extracting("httpStatus.value").isEqualTo(403);
		verify(approvalRequestRepository, never()).findById(10L);
	}

	@Test
	@DisplayName("결재 권한이 없는 직함은 승인할 수 없다")
	void managerWithoutApprovalPermissionCannotApprove() {
		// given
		Manager adjuster = new Manager(2L, "자동차 보상팀", ManagerTitle.CLAIMS_ADJUSTER);
		when(managerRepository.findById(2L)).thenReturn(Optional.of(adjuster));
		when(approvalLineRepository.findById(20L)).thenReturn(Optional.of(pendingLine));

		// when & then
		assertThatThrownBy(() -> service.approve(20L, 2L, "승인"))
				.isInstanceOf(InsuranceException.class)
				.extracting("httpStatus.value").isEqualTo(403);
		verify(approvalRequestRepository, never()).findById(10L);
	}

	@Test
	@DisplayName("이전 결재선이 승인되지 않으면 다음 결재선을 승인할 수 없다")
	void cannotApproveBeforePreviousLine() {
		// given
		ApprovalLine previousLine = new ApprovalLine(
				19L, 10L, 4L, 1,
				ApprovalLineStatus.PENDING, null, null
		);
		ApprovalLine secondLine = new ApprovalLine(
				20L, 10L, 2L, 2,
				ApprovalLineStatus.PENDING, null, null
		);
		when(managerRepository.findById(2L)).thenReturn(Optional.of(approver));
		when(approvalLineRepository.findById(20L)).thenReturn(Optional.of(secondLine));
		when(approvalRequestRepository.findById(10L)).thenReturn(Optional.of(request));
		when(approvalLineRepository.findByApprovalRequestId(10L))
				.thenReturn(List.of(previousLine, secondLine));

		// when & then
		assertThatThrownBy(() -> service.approve(20L, 2L, "승인"))
				.isInstanceOf(InsuranceException.class)
				.extracting("httpStatus.value").isEqualTo(409);
		verify(approvalLineRepository, never()).updateStatus(
				20L, ApprovalLineStatus.PENDING, ApprovalLineStatus.APPROVED, "승인"
		);
	}

	@Test
	@DisplayName("이미 처리된 결재선은 다시 처리할 수 없다")
	void cannotProcessAlreadyProcessedLine() {
		// given
		ApprovalLine alreadyApprovedLine = new ApprovalLine(
				20L, 10L, 2L, 1,
				ApprovalLineStatus.APPROVED, "기존 승인", LocalDateTime.now()
		);
		when(managerRepository.findById(2L)).thenReturn(Optional.of(approver));
		when(approvalLineRepository.findById(20L)).thenReturn(Optional.of(alreadyApprovedLine));
		when(approvalRequestRepository.findById(10L)).thenReturn(Optional.of(request));
		when(approvalLineRepository.findByApprovalRequestId(10L))
				.thenReturn(List.of(alreadyApprovedLine));
		when(approvalLineRepository.updateStatus(
				20L, ApprovalLineStatus.PENDING, ApprovalLineStatus.APPROVED, "재승인"
		)).thenReturn(0);

		// when & then
		assertThatThrownBy(() -> service.approve(20L, 2L, "재승인"))
				.isInstanceOf(InsuranceException.class)
				.extracting("httpStatus.value").isEqualTo(409);
	}

	@Test
	@DisplayName("반려 사유가 없으면 반려할 수 없다")
	void cannotRejectWithoutComment() {
		// when & then
		assertThatThrownBy(() -> service.reject(20L, 2L, " "))
				.isInstanceOf(InsuranceException.class)
				.extracting("httpStatus.value").isEqualTo(400);
		verify(managerRepository, never()).findById(2L);
	}
}
