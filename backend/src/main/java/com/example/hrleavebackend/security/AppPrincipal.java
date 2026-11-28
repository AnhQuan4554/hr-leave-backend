package com.example.hrleavebackend.security;
import com.example.hrleavebackend.user.*;
public record AppPrincipal(Long id, String username, Role role, Long employeeId, Long departmentId) {
    public static AppPrincipal of(User user) {
        var employee = user.getEmployee();
        return new AppPrincipal(user.getId(), user.getUsername(), user.getRole(), employee == null ? null : employee.getId(),
            employee == null ? null : employee.getDepartment().getId());
    }
    public static boolean enabled(User user) {
        return user.isActive() && (user.getEmployee() == null ||
            (user.getEmployee().isActive() && user.getEmployee().getDepartment().isActive()));
    }
}
