package com.example.hrleavebackend.user;

import jakarta.validation.constraints.*;

public final class UserDtos {
    private UserDtos() {}
    public record CreateUserRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{3,60}") String username,
        @NotBlank @Size(min = 8, max = 72) String password, @NotNull Role role, @Positive Long employeeId, @NotNull Boolean active) {}
    public record UpdateUserRequest(@NotNull Role role, @NotNull Boolean active, @Size(min = 8, max = 72) String password) {}
    public record UserResponse(Long id, String username, Role role, boolean active, Long employeeId, String fullName, Long departmentId) {
        public static UserResponse of(User user) {
            var employee = user.getEmployee();
            return new UserResponse(user.getId(), user.getUsername(), user.getRole(), user.isActive(), employee == null ? null : employee.getId(),
                employee == null ? null : employee.getFullName(), employee == null ? null : employee.getDepartment().getId());
        }
    }
}
