package edu.kvgce.campus360.backend.assessment.dto;

import edu.kvgce.campus360.backend.assessment.entity.MarkApprovalState;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MarkResponse(
        Long id,
        Long assessmentId,
        Long studentId,
        String studentUsn,
        BigDecimal obtainedMarks,
        boolean absent,
        String remarks,
        MarkApprovalState approvalState,
        Long enteredBy,
        Long version,
        LocalDateTime updatedAt
) {}
