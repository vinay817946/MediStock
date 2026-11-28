package com.medistock.medistock.controller;

import com.medistock.medistock.dto.*;
import com.medistock.medistock.service.UserAdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {
    private final UserAdminService service;
    public UserAdminController(UserAdminService service) { this.service = service; }
    @GetMapping public List<UserAdminResponse> all() { return service.all(); }
    @PatchMapping("/{id}/role") public UserAdminResponse changeRole(@PathVariable Long id, @Valid @RequestBody UserRoleUpdateRequest request, Authentication auth) { return service.changeRole(id, request, auth.getName()); }
    @PostMapping("/{id}/reset-password") public PasswordResetResponse resetPassword(@PathVariable Long id) { return service.resetPassword(id); }
}
