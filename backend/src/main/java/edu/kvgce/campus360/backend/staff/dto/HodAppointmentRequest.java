package edu.kvgce.campus360.backend.staff.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record HodAppointmentRequest(
        @NotNull Long departmentId,
        @NotNull Long employeeId,
        @NotNull LocalDate effectiveFrom,
        @Size(max = 500) String remarks
) {}
