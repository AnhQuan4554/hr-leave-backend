package com.example.hrleavebackend.department;

import com.example.hrleavebackend.common.PageResponse;
import com.example.hrleavebackend.department.DepartmentDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/departments") @RequiredArgsConstructor @PreAuthorize("hasRole('ADMIN')")
public class DepartmentController {
    private final DepartmentService service;
    @GetMapping
    public PageResponse<DepartmentResponse> list(@RequestParam(required = false) String q,
        @RequestParam(required = false) Boolean active, @ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(q, active, page);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse create(@Valid @RequestBody DepartmentRequest request) { return service.create(request); }
    @PutMapping("/{id}")
    public DepartmentResponse update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) { return service.update(id, request); }
}
