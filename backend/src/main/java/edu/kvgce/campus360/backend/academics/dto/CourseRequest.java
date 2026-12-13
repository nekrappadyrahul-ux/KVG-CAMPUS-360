package edu.kvgce.campus360.backend.academics.dto;

import edu.kvgce.campus360.backend.academics.entity.CourseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CourseRequest(
        @NotNull Long schemeId,
        @NotNull Long departmentId,
        @NotBlank @Size(max = 40) String courseCode,
        @NotBlank @Size(max = 255) String title,
        @NotNull CourseType courseType
) {}
