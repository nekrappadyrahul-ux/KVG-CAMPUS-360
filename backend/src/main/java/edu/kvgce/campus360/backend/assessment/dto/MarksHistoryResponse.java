package edu.kvgce.campus360.backend.assessment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MarksHistoryResponse(
        Long id,
        Long markId,
        BigDecimal oldMarks,
        BigDecimal newMarks,
        String oldState,
        String newState,
        String reason,
        Long changedBy,
        LocalDateTime changedAt
) {}
