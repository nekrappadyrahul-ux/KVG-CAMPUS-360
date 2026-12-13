package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.EmploymentStatus;
import edu.kvgce.campus360.backend.staff.entity.EmploymentType;
import edu.kvgce.campus360.backend.staff.entity.StaffCategory;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StaffResponse(
        Long id,
        Long userId,
        Long collegeId,
        String employeeCode,
        String fullName,
        String gender,
        String officialEmail,
        String personalPhone,
        String emergencyContact,
        LocalDate joiningDate,
        EmploymentType employmentType,
        StaffCategory staffCategory,
        EmploymentStatus employmentStatus,
        Long designationId,
        String designationTitle,
        Long departmentId,
        String departmentCode,
        Long officeId,
        String officeName,
        Long primaryManagerEmployeeId,
        String primaryManagerName,
        String qualification,
        String specialization,
        BigDecimal yearsOfExperience
) {}
