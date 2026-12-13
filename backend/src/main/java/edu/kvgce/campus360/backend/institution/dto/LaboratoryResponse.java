package edu.kvgce.campus360.backend.institution.dto;

public record LaboratoryResponse(
        Long id,
        Long departmentId,
        String departmentCode,
        String code,
        String name,
        String buildingRoom,
        Integer capacity,
        boolean active
) {}
