package edu.kvgce.campus360.backend.staff.dto;

import edu.kvgce.campus360.backend.staff.entity.StaffCategory;

public record DesignationResponse(
        Long id,
        Long collegeId,
        String code,
        String title,
        StaffCategory staffCategory,
        int hierarchyRank
) {}
