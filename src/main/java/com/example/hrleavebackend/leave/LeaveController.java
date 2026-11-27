package com.example.hrleavebackend.leave;

import com.example.hrleavebackend.common.PageResponse;
import com.example.hrleavebackend.leave.LeaveDtos.*;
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
import java.time.LocalDate;

@RestController @RequestMapping("/api/leave-requests") @RequiredArgsConstructor
public class LeaveController {
    private final LeaveService service;
    @GetMapping @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public PageResponse<LeaveResponse> list(@AuthenticationPrincipal AppPrincipal actor,
        @RequestParam(required = false) LeaveStatus status, @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate, @RequestParam(required = false) Long employeeId,
        @ParameterObject @PageableDefault(sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable page) {
        return service.list(actor, status, fromDate, toDate, employeeId, page);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('EMPLOYEE')")
    public LeaveResponse create(@AuthenticationPrincipal AppPrincipal actor, @Valid @RequestBody CreateLeaveRequest request) {
        return service.create(actor, request);
    }
    @PatchMapping("/{id}/approve") @PreAuthorize("hasRole('MANAGER')")
    public LeaveResponse approve(@AuthenticationPrincipal AppPrincipal actor, @PathVariable Long id) { return service.approve(actor, id); }
    @PatchMapping("/{id}/reject") @PreAuthorize("hasRole('MANAGER')")
    public LeaveResponse reject(@AuthenticationPrincipal AppPrincipal actor, @PathVariable Long id,
        @Valid @RequestBody RejectLeaveRequest request) { return service.reject(actor, id, request); }
}
