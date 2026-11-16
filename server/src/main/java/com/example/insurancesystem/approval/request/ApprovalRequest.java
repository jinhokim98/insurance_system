package com.example.insurancesystem.approval.request;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ApprovalRequest {
    private long id;
    private long receiptId;
    private long requestedByManagerId;
    private ApprovalType approvalType;
    private long amount;
    private ApprovalRequestStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
