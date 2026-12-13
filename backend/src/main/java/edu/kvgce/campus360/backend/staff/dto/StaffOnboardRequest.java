package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.EmploymentType;
import edu.kvgce.campus360.backend.staff.entity.StaffCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StaffOnboardRequest(
        @NotNull Long collegeId,
        @Size(max = 40) String employeeCode,
        @NotBlank @Size(max = 200) String fullName,
        @Size(max = 32) String gender,
        @NotBlank @Email @Size(max = 180) String officialEmail,
        @Size(max = 30) String personalPhone,
        @Size(max = 100) String emergencyContact,
        @NotNull LocalDate joiningDate,
        @NotNull EmploymentType employmentType,
        @NotNull StaffCategory staffCategory,
        Long designationId,
        Long departmentId,
        Long officeId,
        Long reportingManagerEmployeeId,
        @Size(max = 255) String qualification,
        @Size(max = 255) String specialization,
        @DecimalMin("0.0") BigDecimal yearsOfExperience,
        @Size(max = 500) String addressLine,
        boolean createLoginAccount,
        @Size(max = 100) String username,
        @Size(min = 12, max = 128) String initialPassword,
        @Size(max = 64) String initialRoleCode
) {}
