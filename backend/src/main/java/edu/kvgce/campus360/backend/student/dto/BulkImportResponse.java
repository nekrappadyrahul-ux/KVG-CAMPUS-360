package edu.kvgce.campus360.backend.student.dto;

import java.util.List;

public record BulkImportResponse(
        int importedCount,
        int skippedCount,
        List<String> skippedReasons
) {}
