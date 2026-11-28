package com.example.hrleavebackend.department;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class DepartmentDtos {
    private DepartmentDtos() {}
    public record DepartmentRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,30}") String code,
        @NotBlank @Size(max = 150) String name, @NotNull Boolean active) {}
    public record DepartmentResponse(Long id, String code, String name, boolean active, Instant createdAt, Instant updatedAt) {
        public static DepartmentResponse of(Department department) {
            return new DepartmentResponse(department.getId(), department.getCode(), department.getName(), department.isActive(),
                department.getCreatedAt(), department.getUpdatedAt());
        }
    }
}
