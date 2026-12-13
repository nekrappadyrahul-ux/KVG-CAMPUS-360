package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.AdmissionQuota;
import edu.kvgce.campus360.backend.student.entity.EntryType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record StudentRegisterRequest(
        @NotNull Long collegeId,
        @NotNull Long departmentId,
        @NotNull Long programmeId,
        @NotNull Long schemeId,
        @NotBlank @Size(max = 64) String admissionNumber,
        @Size(max = 32) String usn,
        @NotBlank @Size(max = 200) String fullName,
        LocalDate dateOfBirth,
        @Email @Size(max = 180) String officialEmail,
        @Size(max = 30) String phone,
        @Size(max = 100) String emergencyContact,
        @Size(max = 500) String addressLine,
        @Size(max = 10) String bloodGroup,
        @Min(1980) int admissionYear,
        @NotNull EntryType entryType,
        @Size(max = 64) String admissionCategory,
        AdmissionQuota admissionQuota,
        @Min(1) int currentSemester,
        Long currentSectionId,
        boolean hostelResident,
        boolean createLoginAccount,
        @Size(max = 100) String username,
        @Size(min = 12, max = 128) String initialPassword
) {}
