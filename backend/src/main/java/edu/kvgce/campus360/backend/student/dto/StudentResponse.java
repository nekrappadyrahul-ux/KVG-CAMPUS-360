package edu.kvgce.campus360.backend.student.dto;

import edu.kvgce.campus360.backend.student.entity.AdmissionQuota;
import edu.kvgce.campus360.backend.student.entity.EntryType;
import edu.kvgce.campus360.backend.student.entity.StudentStatus;
import java.time.LocalDate;

public record StudentResponse(
        Long id,
        Long userId,
        Long collegeId,
        Long departmentId,
        String departmentCode,
        Long programmeId,
        String programmeCode,
        Long schemeId,
        String schemeCode,
        String admissionNumber,
        String usn,
        String fullName,
        LocalDate dateOfBirth,
        String officialEmail,
        String phone,
        int admissionYear,
        EntryType entryType,
        AdmissionQuota admissionQuota,
        int currentSemester,
        Long currentSectionId,
        String currentSectionCode,
        StudentStatus studentStatus,
        boolean hostelResident
) {}
