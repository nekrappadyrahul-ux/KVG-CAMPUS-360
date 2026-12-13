package edu.kvgce.campus360.backend.academics.dto;

import edu.kvgce.campus360.backend.academics.entity.AllocationRole;
import jakarta.validation.constraints.NotNull;

public record SubjectAllocationRequest(
        @NotNull Long subjectId,
        @NotNull Long sectionId,
        @NotNull Long employeeId,
        @NotNull Long academicYearId,
        @NotNull AllocationRole allocationRole
) {}
