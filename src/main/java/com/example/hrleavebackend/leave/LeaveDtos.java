package com.example.hrleavebackend.leave;

import com.example.hrleavebackend.security.AppPrincipal;
import com.example.hrleavebackend.user.Role;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.Objects;

public final class LeaveDtos {
    private LeaveDtos() {}
    public record CreateLeaveRequest(@NotNull LocalDate fromDate, @NotNull LocalDate toDate,
        @NotBlank @Size(max = 1000) String reason) {}
    public record RejectLeaveRequest(@NotBlank @Size(max = 1000) String rejectionReason) {}
    public record LeaveResponse(Long id, Long employeeId, String employeeCode, String employeeName, String departmentName,
        LocalDate fromDate, LocalDate toDate, String reason, LeaveStatus status, Long approverId, String approverName,
        Instant approvedAt, String rejectionReason, Instant createdAt, boolean canApprove) {
        public static LeaveResponse of(LeaveRequest leave, AppPrincipal actor) {
            var employee = leave.getEmployee();
            var approver = leave.getApprover();
            boolean allowed = actor.role() == Role.MANAGER && leave.getStatus() == LeaveStatus.PENDING &&
                !Objects.equals(actor.employeeId(), employee.getId()) && employee.getManager() != null &&
                Objects.equals(actor.employeeId(), employee.getManager().getId()) &&
                Objects.equals(actor.departmentId(), employee.getDepartment().getId());
            return new LeaveResponse(leave.getId(), employee.getId(), employee.getEmployeeCode(), employee.getFullName(),
                employee.getDepartment().getName(), leave.getFromDate(), leave.getToDate(), leave.getReason(), leave.getStatus(),
                approver == null ? null : approver.getId(), approver == null ? null : approver.getFullName(),
                leave.getApprovedAt(), leave.getRejectionReason(), leave.getCreatedAt(), allowed);
        }
    }
}
