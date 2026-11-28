package com.medistock.medistock.service;

import com.medistock.medistock.dto.*;
import com.medistock.medistock.entity.*;
import com.medistock.medistock.exception.ResourceNotFoundException;
import com.medistock.medistock.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.security.SecureRandom;
import java.util.*;

@Service
public class UserAdminService {
    private final UserRepository users; private final RoleRepository roles;
    private final PasswordEncoder encoder; private final SecureRandom random = new SecureRandom();
    public UserAdminService(UserRepository users, RoleRepository roles, PasswordEncoder encoder) { this.users = users; this.roles = roles; this.encoder = encoder; }
    @Transactional(readOnly = true) public List<UserAdminResponse> all() { return users.findAll().stream().sorted(Comparator.comparing(User::getName)).map(this::response).toList(); }
    @Transactional public UserAdminResponse changeRole(Long id, UserRoleUpdateRequest request, String actor) {
        String roleName = request.role().trim().toUpperCase(Locale.ROOT);
        if (!List.of("ADMIN","PHARMACIST","STAFF").contains(roleName)) throw new IllegalArgumentException("Invalid role");
        User user = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole().getName().equals("ADMIN") && !roleName.equals("ADMIN") && users.countByRole_Name("ADMIN") <= 1)
            throw new IllegalArgumentException("The final administrator cannot be demoted");
        Role role = roles.findByName(roleName).orElseThrow(() -> new ResourceNotFoundException("Role not found"));
        user.setRole(role); return response(users.save(user));
    }
    @Transactional public PasswordResetResponse resetPassword(Long id) {
        User user=users.findById(id).orElseThrow(()->new ResourceNotFoundException("User not found"));
        String alphabet="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#"; StringBuilder password=new StringBuilder();
        for(int i=0;i<14;i++) password.append(alphabet.charAt(random.nextInt(alphabet.length())));
        user.setPassword(encoder.encode(password)); users.save(user); return new PasswordResetResponse(user.getEmail(),password.toString());
    }
    private UserAdminResponse response(User u) { return new UserAdminResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().getName()); }
}
