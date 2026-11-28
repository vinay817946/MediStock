package com.medistock.medistock.service;

import com.medistock.medistock.dto.*;
import com.medistock.medistock.entity.User;
import com.medistock.medistock.exception.ResourceNotFoundException;
import com.medistock.medistock.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {
    private final UserRepository users; private final PasswordEncoder encoder;
    public ProfileService(UserRepository users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }
    @Transactional(readOnly = true) public ProfileResponse get(String email) { return response(find(email)); }
    @Transactional public ProfileResponse update(String email, ProfileUpdateRequest request) {
        User user = find(email); user.setName(request.name().trim()); return response(users.save(user));
    }
    @Transactional public void changePassword(String email, PasswordChangeRequest request) {
        User user = find(email);
        if (!encoder.matches(request.currentPassword(), user.getPassword())) throw new IllegalArgumentException("Current password is incorrect");
        if (encoder.matches(request.newPassword(), user.getPassword())) throw new IllegalArgumentException("New password must be different");
        user.setPassword(encoder.encode(request.newPassword())); users.save(user);
    }
    private User find(String email) { return users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found")); }
    private ProfileResponse response(User u) { return new ProfileResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().getName()); }
}
