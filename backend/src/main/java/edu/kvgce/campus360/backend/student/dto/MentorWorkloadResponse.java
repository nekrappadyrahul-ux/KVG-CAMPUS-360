package edu.kvgce.campus360.backend.student.dto;

public record MentorWorkloadResponse(
        Long mentorEmployeeId,
        String employeeCode,
        String fullName,
        long activeMenteeCount
) {}
