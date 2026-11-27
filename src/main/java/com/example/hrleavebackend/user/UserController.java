package com.example.hrleavebackend.user;

import com.example.hrleavebackend.common.PageResponse;
import com.example.hrleavebackend.security.AppPrincipal;
import com.example.hrleavebackend.user.UserDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/users") @RequiredArgsConstructor @PreAuthorize("hasRole('ADMIN')")
public class UserController {
    private final UserService service;
    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(required = false) String q, @RequestParam(required = false) Role role,
        @RequestParam(required = false) Boolean active, @ParameterObject @PageableDefault(sort = "id") Pageable page) {
        return service.list(q, role, active, page);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) { return service.create(request); }
    @PutMapping("/{id}")
    public UserResponse update(@AuthenticationPrincipal AppPrincipal actor, @PathVariable Long id,
        @Valid @RequestBody UpdateUserRequest request) { return service.update(actor, id, request); }
}
