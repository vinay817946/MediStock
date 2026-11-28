package com.medistock.medistock.controller;

import com.medistock.medistock.dto.*;
import com.medistock.medistock.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {
    private final ProfileService service;
    public ProfileController(ProfileService service) { this.service = service; }
    @GetMapping public ProfileResponse get(Authentication auth) { return service.get(auth.getName()); }
    @PutMapping public ProfileResponse update(@Valid @RequestBody ProfileUpdateRequest request, Authentication auth) { return service.update(auth.getName(), request); }
    @PostMapping("/change-password") public ResponseEntity<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request, Authentication auth) { service.changePassword(auth.getName(), request); return ResponseEntity.noContent().build(); }
}
