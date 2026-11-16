package com.example.insurancesystem.approval.line;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ApprovalLine {
    private long id;
    private long approvalRequestId;
    private long managerId;
    private int stepOrder;
    private ApprovalLineStatus status;
    private String comment;
    private LocalDateTime processedAt;
}
