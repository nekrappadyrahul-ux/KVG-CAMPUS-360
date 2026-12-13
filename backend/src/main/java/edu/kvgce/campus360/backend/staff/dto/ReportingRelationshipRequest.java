package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.RelationshipType;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ReportingRelationshipRequest(
        @NotNull Long managerEmployeeId,
        @NotNull RelationshipType relationshipType,
        @NotNull LocalDate effectiveFrom
) {}
