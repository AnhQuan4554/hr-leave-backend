package com.example.hrleavebackend.department;

import com.example.hrleavebackend.common.*;
import com.example.hrleavebackend.department.DepartmentDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class DepartmentService {
    private final DepartmentRepository repository;

    public PageResponse<DepartmentResponse> list(String search, Boolean active, Pageable page) {
        Paging.validate(page, "id", "code", "name", "active", "createdAt", "updatedAt");
        Specification<Department> spec = (root, query, builder) -> builder.conjunction();
        if (search != null && !search.isBlank()) {
            spec = spec.and((root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("code")), Paging.like(search), '\\'),
                builder.like(builder.lower(root.get("name")), Paging.like(search), '\\')));
        }
        if (active != null) spec = spec.and((root, query, builder) -> builder.equal(root.get("active"), active));
        return PageResponse.of(repository.findAll(spec, page).map(DepartmentResponse::of));
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) { return save(new Department(), request); }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        return save(repository.findById(id).orElseThrow(() -> AppException.notFound("phòng ban")), request);
    }

    private DepartmentResponse save(Department department, DepartmentRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        boolean duplicate = department.getId() == null ? repository.existsByCodeIgnoreCase(code)
            : repository.existsByCodeIgnoreCaseAndIdNot(code, department.getId());
        if (duplicate) throw AppException.conflict("DEPARTMENT_CODE_EXISTS", "Mã phòng ban đã tồn tại");
        department.setCode(code);
        department.setName(request.name().trim());
        department.setActive(request.active());
        return DepartmentResponse.of(repository.saveAndFlush(department));
    }
}
