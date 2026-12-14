package com.example.demo.service;

import com.example.demo.dto.RegisterRequestDTO;
import com.example.demo.dto.LoginRequestDTO;
import com.example.demo.dto.AuthResponseDTO;
import com.example.demo.repository.RoleRepository;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.JwtUtil;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import java.util.HashMap;
import java.util.Map;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtUtil jwtUtil;

    // Roles that are allowed to be self-selected during registration
    private static final Set<String> ALLOWED_SELF_REGISTER_ROLES = Set.of("STUDENT", "TEACHER");

    public void registerUser(RegisterRequestDTO request) {

        // Check if email already exists
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email already exists!");
        }

        // Create User Entity Object
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        Set<Role> rolesToAssign = new HashSet<>();
        boolean includesTeacher = false;

        for (String requestedRole : request.getSelectedRoles()) {

            String normalizedRole = requestedRole.trim().toUpperCase();

            // Reject anything that isn't STUDENT or TEACHER (blocks ADMIN self-assignment)
            if (!ALLOWED_SELF_REGISTER_ROLES.contains(normalizedRole)) {
                throw new RuntimeException("Invalid role selected: " + requestedRole);
            }

            if (normalizedRole.equals("TEACHER")) {
                includesTeacher = true;
            }

            Role role = roleRepository
                    .findByName("ROLE_" + normalizedRole)
                    .orElseThrow(() ->
                            new RuntimeException(normalizedRole + " role not found"));

            rolesToAssign.add(role);
        }

        user.setRoles(rolesToAssign);

        // "verified" now means "teacher role is approved".
        // Pure STUDENT-only registration doesn't need any approval, so mark true immediately.
        // Any registration that includes TEACHER (alone or combined with STUDENT) starts unverified.
        user.setVerified(!includesTeacher);

        userRepository.save(user);
    }

    public AuthResponseDTO loginUser(LoginRequestDTO request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Wrong password");
        }

        // Login is NEVER blocked here, regardless of teacher verification status.
        // Instead, the TEACHER authority is conditionally included in the token below.
        List<String> roleNames = buildTokenRoles(user);

        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), roleNames);
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        // Store refresh token in DB (allow-list approach for revocation)
        user.setRefreshToken(refreshToken);
        userRepository.save(user);

        return new AuthResponseDTO(accessToken, refreshToken);
    }

    @org.springframework.transaction.annotation.Transactional
    public AuthResponseDTO refreshAccessToken(String incomingRefreshToken) {

        if (!jwtUtil.validateRefreshToken(incomingRefreshToken)) {
            throw new RuntimeException("Invalid or expired refresh token");
        }

        String email = jwtUtil.extractEmailFromRefreshToken(incomingRefreshToken);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Recompute roles so recently approved teacher permissions are reflected.
        // Roles are fetched eagerly by the User entity before the bulk update clears
        // the persistence context.
        List<String> roleNames = buildTokenRoles(user);

        String newAccessToken = jwtUtil.generateAccessToken(user.getEmail(), roleNames);
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        // Compare-and-set: replace RT-1 only if it is still the current DB token.
        // A concurrent request using RT-1 will update zero rows after the first wins.
        int updatedRows = userRepository.rotateRefreshToken(
                user.getId(),
                incomingRefreshToken,
                newRefreshToken
        );

        if (updatedRows != 1) {
            throw new RuntimeException("Refresh token has been revoked or already used");
        }

        return new AuthResponseDTO(newAccessToken, newRefreshToken);
    }

    /**
     * Builds the list of role names that should go into a JWT for this user.
     * STUDENT (and any other non-TEACHER role) is always included if assigned.
     * TEACHER is only included if the user's teacher status has been verified by an admin.
     */
    private List<String> buildTokenRoles(User user) {
        return user.getRoles().stream()
                .filter(role -> {
                    if (role.getName().equals("ROLE_TEACHER")) {
                        return user.isVerified();
                    }
                    return true;
                })
                .map(Role::getName)
                .collect(Collectors.toList());
    }

    public String approveTeacher(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean isTeacher = user.getRoles().stream()
                .anyMatch(role -> role.getName().equals("ROLE_TEACHER"));

        if (!isTeacher) {
            throw new RuntimeException("This user is not a teacher");
        }

        user.setVerified(true);
        userRepository.save(user);
        return "Teacher Approved Successfully 😎";
    }


    public List<Map<String, Object>> getAllUsersBasicInfo() {
    return userRepository.findAll().stream()
            .map(u -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", u.getId());
                map.put("email", u.getEmail());
                map.put("verified", u.isVerified());
                map.put("roles", u.getRoles().stream()
                        .map(Role::getName)
                        .collect(Collectors.toList()));
                return map;
            })
            .collect(Collectors.toList());
}
}