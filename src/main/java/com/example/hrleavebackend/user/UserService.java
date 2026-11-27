package com.example.hrleavebackend.user;

import com.example.hrleavebackend.common.*;
import com.example.hrleavebackend.employee.EmployeeRepository;
import com.example.hrleavebackend.security.AppPrincipal;
import com.example.hrleavebackend.user.UserDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;
    private final EmployeeRepository employees;
    private final PasswordEncoder passwords;

    public PageResponse<UserResponse> list(String search, Role role, Boolean active, Pageable page) {
        Paging.validate(page, "id", "username", "role", "active", "createdAt", "updatedAt");
        Specification<User> spec = (root, query, builder) -> builder.conjunction();
        if (search != null && !search.isBlank()) spec = spec.and((root, query, builder) ->
            builder.like(builder.lower(root.get("username")), Paging.like(search), '\\'));
        if (role != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("role"), role));
        if (active != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("active"), active));
        return PageResponse.of(users.findAll(spec, page).map(UserResponse::of));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String username = request.username().toLowerCase(Locale.ROOT);
        if (users.existsByUsernameIgnoreCase(username)) throw AppException.conflict("USERNAME_EXISTS", "Tên đăng nhập đã tồn tại");
        var user = new User();
        if (request.employeeId() != null) {
            if (users.existsByEmployeeId(request.employeeId())) throw AppException.conflict("EMPLOYEE_ACCOUNT_EXISTS", "Nhân sự đã có tài khoản");
            user.setEmployee(employees.findById(request.employeeId()).filter(e -> e.isActive())
                .orElseThrow(() -> AppException.badRequest("INVALID_EMPLOYEE", "Nhân sự không tồn tại hoặc đã ngừng hoạt động")));
        }
        if (request.role() != Role.ADMIN && user.getEmployee() == null) {
            throw AppException.badRequest("EMPLOYEE_REQUIRED", "Tài khoản MANAGER/EMPLOYEE phải được gán hồ sơ nhân sự");
        }
        user.setUsername(username);
        user.setPasswordHash(encode(request.password()));
        user.setRole(request.role());
        user.setActive(request.active());
        return UserResponse.of(users.saveAndFlush(user));
    }

    @Transactional
    public UserResponse update(AppPrincipal actor, Long id, UpdateUserRequest request) {
        var user = users.findById(id).orElseThrow(() -> AppException.notFound("tài khoản"));
        if (actor.id().equals(id) && (request.role() != Role.ADMIN || !request.active())) {
            throw AppException.conflict("CANNOT_DISABLE_SELF", "Không thể tự khóa hoặc bỏ quyền quản trị của tài khoản đang sử dụng");
        }
        if (request.role() != Role.ADMIN && user.getEmployee() == null) {
            throw AppException.badRequest("EMPLOYEE_REQUIRED", "Tài khoản MANAGER/EMPLOYEE phải có hồ sơ nhân sự");
        }
        if (user.getEmployee() != null && user.getRole() == Role.MANAGER &&
            (request.role() != Role.MANAGER || !request.active()) && employees.existsByManagerId(user.getEmployee().getId())) {
            throw AppException.conflict("MANAGER_HAS_REPORTS", "Cần gán lại nhân viên thuộc quyền trước khi khóa hoặc đổi vai trò quản lý");
        }
        user.setRole(request.role());
        user.setActive(request.active());
        if (request.password() != null) user.setPasswordHash(encode(request.password()));
        return UserResponse.of(users.saveAndFlush(user));
    }

    private String encode(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw AppException.badRequest("INVALID_PASSWORD", "Mật khẩu không được dài quá 72 byte UTF-8");
        }
        return passwords.encode(password);
    }
}
