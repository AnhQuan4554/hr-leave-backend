package com.example.hrleavebackend.employee;

import jakarta.validation.constraints.*;

public final class EmployeeDtos {
    private EmployeeDtos() {}
    public record EmployeeRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,30}") String employeeCode,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Positive Long departmentId, @Positive Long managerId, @NotNull Boolean active) {}
    public record EmployeeResponse(Long id, String employeeCode, String fullName, String email, Long departmentId,
        String departmentName, Long managerId, String managerName, boolean active) {
        public static EmployeeResponse of(Employee employee) {
            var manager = employee.getManager();
            return new EmployeeResponse(employee.getId(), employee.getEmployeeCode(), employee.getFullName(), employee.getEmail(),
                employee.getDepartment().getId(), employee.getDepartment().getName(), manager == null ? null : manager.getId(),
                manager == null ? null : manager.getFullName(), employee.isActive());
        }
    }
}
