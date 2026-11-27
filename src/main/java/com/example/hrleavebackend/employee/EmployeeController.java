package com.example.hrleavebackend.employee;

import com.example.hrleavebackend.common.PageResponse;
import com.example.hrleavebackend.employee.EmployeeDtos.*;
import com.example.hrleavebackend.security.AppPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/employees") @RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService service;
    @GetMapping @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public PageResponse<EmployeeResponse> list(@AuthenticationPrincipal AppPrincipal user,
        @RequestParam(required = false) String q, @RequestParam(required = false) Long departmentId,
        @RequestParam(required = false) Boolean active, @ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(user, q, departmentId, active, page);
    }
    @GetMapping("/me") public EmployeeResponse me(@AuthenticationPrincipal AppPrincipal user) { return service.me(user); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) { return service.create(request); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) { return service.update(id, request); }
}
