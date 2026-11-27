package com.example.hrleavebackend.leave;

import com.example.hrleavebackend.common.*;
import com.example.hrleavebackend.employee.EmployeeRepository;
import com.example.hrleavebackend.leave.LeaveDtos.*;
import com.example.hrleavebackend.security.AppPrincipal;
import com.example.hrleavebackend.user.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.Objects;

@Slf4j @Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class LeaveService {
    private final LeaveRequestRepository leaves;
    private final EmployeeRepository employees;

    public PageResponse<LeaveResponse> list(AppPrincipal actor, LeaveStatus status, LocalDate fromDate,
        LocalDate toDate, Long employeeId, Pageable page) {
        Paging.validate(page, "id", "fromDate", "toDate", "status", "createdAt", "updatedAt");
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw AppException.badRequest("INVALID_DATE_RANGE", "Ngày bắt đầu không được sau ngày kết thúc");
        }
        Specification<LeaveRequest> spec = scope(actor);
        if (status != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("status"), status));
        if (fromDate != null) spec = spec.and((root, query, builder) -> builder.greaterThanOrEqualTo(root.get("toDate"), fromDate));
        if (toDate != null) spec = spec.and((root, query, builder) -> builder.lessThanOrEqualTo(root.get("fromDate"), toDate));
        if (employeeId != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("employee").get("id"), employeeId));
        return PageResponse.of(leaves.findAll(spec, page).map(leave -> LeaveResponse.of(leave, actor)));
    }

    private Specification<LeaveRequest> scope(AppPrincipal actor) {
        if (actor.role() == Role.EMPLOYEE) return (root, query, builder) -> builder.equal(root.get("employee").get("id"), actor.employeeId());
        if (actor.role() == Role.MANAGER) return (root, query, builder) -> builder.equal(root.get("employee").get("department").get("id"), actor.departmentId());
        throw AppException.forbidden();
    }

    @Transactional
    public LeaveResponse create(AppPrincipal actor, CreateLeaveRequest request) {
        if (actor.role() != Role.EMPLOYEE || actor.employeeId() == null) throw AppException.forbidden();
        if (request.fromDate().isAfter(request.toDate())) {
            throw AppException.badRequest("INVALID_DATE_RANGE", "Ngày bắt đầu không được sau ngày kết thúc");
        }
        // Lock the employee before reading overlaps so concurrent submissions serialize.
        var employee = employees.findLockedById(actor.employeeId()).orElseThrow(() -> AppException.notFound("nhân sự"));
        if (leaves.overlaps(employee.getId(), request.fromDate(), request.toDate())) {
            throw AppException.conflict("LEAVE_DATE_OVERLAP", "Khoảng thời gian nghỉ phép bị trùng với đơn đang chờ hoặc đã duyệt");
        }
        var leave = new LeaveRequest();
        leave.setEmployee(employee);
        leave.setFromDate(request.fromDate());
        leave.setToDate(request.toDate());
        leave.setReason(request.reason().trim());
        leaves.saveAndFlush(leave);
        log.info("Leave request {} created by employee {}", leave.getId(), employee.getId());
        return LeaveResponse.of(leave, actor);
    }

    @Transactional
    public LeaveResponse approve(AppPrincipal actor, Long id) { return decide(actor, id, null); }

    @Transactional
    public LeaveResponse reject(AppPrincipal actor, Long id, RejectLeaveRequest request) {
        return decide(actor, id, request.rejectionReason().trim());
    }

    private LeaveResponse decide(AppPrincipal actor, Long id, String rejectionReason) {
        var leave = leaves.findLockedById(id).orElseThrow(() -> AppException.notFound("đơn nghỉ phép"));
        var employee = leave.getEmployee();
        if (actor.role() != Role.MANAGER || actor.employeeId() == null || Objects.equals(actor.employeeId(), employee.getId()) ||
            employee.getManager() == null || !Objects.equals(employee.getManager().getId(), actor.employeeId()) ||
            !Objects.equals(employee.getDepartment().getId(), actor.departmentId())) throw AppException.forbidden();
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw AppException.conflict("LEAVE_ALREADY_PROCESSED", "Chỉ đơn PENDING mới được duyệt hoặc từ chối");
        }
        leave.setStatus(rejectionReason == null ? LeaveStatus.APPROVED : LeaveStatus.REJECTED);
        leave.setApprover(employees.getReferenceById(actor.employeeId()));
        leave.setApprovedAt(Instant.now());
        leave.setRejectionReason(rejectionReason);
        leaves.saveAndFlush(leave);
        log.info("Leave request {} changed to {} by manager {}", id, leave.getStatus(), actor.employeeId());
        return LeaveResponse.of(leave, actor);
    }
}
