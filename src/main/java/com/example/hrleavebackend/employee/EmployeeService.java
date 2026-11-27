package com.example.hrleavebackend.employee;

import com.example.hrleavebackend.common.*;
import com.example.hrleavebackend.department.DepartmentRepository;
import com.example.hrleavebackend.employee.EmployeeDtos.*;
import com.example.hrleavebackend.security.AppPrincipal;
import com.example.hrleavebackend.user.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class EmployeeService {
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final UserRepository users;

    public PageResponse<EmployeeResponse> list(AppPrincipal actor, String search, Long departmentId, Boolean active, Pageable page) {
        Paging.validate(page, "id", "employeeCode", "fullName", "email", "active", "createdAt", "updatedAt");
        Long scope = departmentId;
        if (actor.role() == Role.MANAGER) {
            if (departmentId != null && !departmentId.equals(actor.departmentId())) throw AppException.forbidden();
            scope = actor.departmentId();
        }
        final Long departmentScope = scope;
        Specification<Employee> spec = (root, query, builder) -> builder.conjunction();
        if (departmentScope != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("department").get("id"), departmentScope));
        if (active != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("active"), active));
        if (search != null && !search.isBlank()) spec = spec.and((root, query, builder) -> builder.or(
            builder.like(builder.lower(root.get("employeeCode")), Paging.like(search), '\\'),
            builder.like(builder.lower(root.get("fullName")), Paging.like(search), '\\'),
            builder.like(builder.lower(root.get("email")), Paging.like(search), '\\')));
        return PageResponse.of(employees.findAll(spec, page).map(EmployeeResponse::of));
    }

    public EmployeeResponse me(AppPrincipal actor) {
        if (actor.employeeId() == null) throw AppException.notFound("hồ sơ nhân sự của tài khoản này");
        return EmployeeResponse.of(employees.findById(actor.employeeId()).orElseThrow(() -> AppException.notFound("nhân sự")));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) { return save(new Employee(), request); }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        return save(employees.findById(id).orElseThrow(() -> AppException.notFound("nhân sự")), request);
    }

    private EmployeeResponse save(Employee employee, EmployeeRequest request) {
        var department = departments.findById(request.departmentId()).filter(d -> d.isActive())
            .orElseThrow(() -> AppException.badRequest("INVALID_DEPARTMENT", "Phòng ban không tồn tại hoặc đã ngừng hoạt động"));
        if (employee.getId() != null && !employee.getDepartment().getId().equals(department.getId())
            && employees.existsByManagerId(employee.getId())) {
            throw AppException.conflict("MANAGER_HAS_REPORTS", "Cần gán lại nhân viên thuộc quyền trước khi chuyển phòng ban quản lý");
        }
        Employee manager = null;
        if (request.managerId() != null) {
            manager = employees.findById(request.managerId()).orElseThrow(() -> AppException.notFound("người quản lý"));
            if (!manager.isActive() || !manager.getDepartment().getId().equals(department.getId())
                || !users.existsByEmployeeIdAndRoleAndActiveTrue(manager.getId(), Role.MANAGER)) {
                throw AppException.badRequest("INVALID_MANAGER", "Người quản lý phải có tài khoản MANAGER đang hoạt động trong cùng phòng ban");
            }
            var seen = new HashSet<Long>();
            for (Employee current = manager; current != null; current = current.getManager()) {
                if (current.getId().equals(employee.getId()) || !seen.add(current.getId())) {
                    throw AppException.badRequest("MANAGER_CYCLE", "Quan hệ quản lý không được tạo vòng lặp");
                }
            }
        }
        employee.setEmployeeCode(request.employeeCode().toUpperCase(Locale.ROOT));
        employee.setFullName(request.fullName().trim());
        employee.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        employee.setDepartment(department);
        employee.setManager(manager);
        employee.setActive(request.active());
        return EmployeeResponse.of(employees.saveAndFlush(employee));
    }
}
