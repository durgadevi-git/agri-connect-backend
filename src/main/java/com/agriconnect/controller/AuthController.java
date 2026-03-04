package com.agriconnect.controller;

import com.agriconnect.config.JwtUtil;
import com.agriconnect.dto.AuthDto;
import com.agriconnect.entity.User;
import com.agriconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthDto.RegisterRequest req) {
        if (req.getName() == null || req.getEmail() == null || req.getPassword() == null || req.getRole() == null)
            return ResponseEntity.badRequest().body(Map.of("error", "Name, email, password, role required"));

        User.Role role;
        try { role = User.Role.valueOf(req.getRole()); }
        catch (IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("error", "Invalid role")); }

        if (userRepo.existsByEmail(req.getEmail()))
            return ResponseEntity.status(409).body(Map.of("error", "Email already registered"));

        User user = User.builder()
                .name(req.getName()).email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .role(role).phone(req.getPhone()).location(req.getLocation())
                .profileImg(req.getProfileImg()).bio(req.getBio()).build();

        user = userRepo.save(user);
        String token = jwtUtil.generateToken(user.getId(), user.getName(), user.getEmail(), user.getRole().name());

        return ResponseEntity.status(201).body(AuthDto.AuthResponse.builder()
                .message("Registered successfully!")
                .token(token)
                .user(AuthDto.UserDto.from(user))
                .build());
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthDto.LoginRequest req) {
        if (req.getEmail() == null || req.getPassword() == null)
            return ResponseEntity.badRequest().body(Map.of("error", "Email and password required"));

        var userOpt = userRepo.findByEmail(req.getEmail());
        if (userOpt.isEmpty())
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password"));

        User user = userOpt.get();
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword()))
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password"));

        user.setIsOnline(true);
        userRepo.save(user);

        String token = jwtUtil.generateToken(user.getId(), user.getName(), user.getEmail(), user.getRole().name());
        return ResponseEntity.ok(AuthDto.AuthResponse.builder()
                .message("Login successful!")
                .token(token)
                .user(AuthDto.UserDto.from(user))
                .build());
    }

    /**
     * POST /api/auth/forgot-password
     * Body: { "email": "user@gmail.com" }
     * Generates a reset token and returns it (in production you'd email it).
     * For this app: returns the token directly so frontend can show a reset form.
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        if (email == null || email.isBlank())
            return ResponseEntity.badRequest().body(Map.of("error", "Email required"));

        var userOpt = userRepo.findByEmail(email.trim().toLowerCase());
        // Always return 200 to avoid email enumeration — but if found, generate token
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            String token = UUID.randomUUID().toString().replace("-", "").substring(0, 32);
            user.setResetToken(token);
            user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(30));
            userRepo.save(user);
            // In production you'd send email. For demo: return token in response.
            return ResponseEntity.ok(Map.of(
                    "message", "Reset token generated. Use it to set a new password.",
                    "resetToken", token,   // frontend will use this
                    "note", "In production this would be emailed to " + email
            ));
        }
        return ResponseEntity.ok(Map.of("message", "If that email exists, a reset link has been sent."));
    }

    /**
     * POST /api/auth/reset-password
     * Body: { "resetToken": "...", "newPassword": "..." }
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        String token = body.get("resetToken");
        String newPassword = body.get("newPassword");

        if (token == null || newPassword == null || newPassword.length() < 6)
            return ResponseEntity.badRequest().body(Map.of("error", "Valid reset token and new password (min 6 chars) required"));

        var userOpt = userRepo.findByResetToken(token);
        if (userOpt.isEmpty())
            return ResponseEntity.status(400).body(Map.of("error", "Invalid or expired reset token"));

        User user = userOpt.get();
        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now()))
            return ResponseEntity.status(400).body(Map.of("error", "Reset token has expired. Please request a new one."));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepo.save(user);

        return ResponseEntity.ok(Map.of("message", "Password reset successfully! You can now log in with your new password."));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(AuthDto.UserDto.from(userRepo.findById(user.getId()).orElse(user)));
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@AuthenticationPrincipal User user,
                                           @RequestBody AuthDto.UpdateProfileRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        User u = userRepo.findById(user.getId()).orElseThrow();
        if (req.getName() != null) u.setName(req.getName());
        if (req.getPhone() != null) u.setPhone(req.getPhone());
        if (req.getLocation() != null) u.setLocation(req.getLocation());
        if (req.getBio() != null) u.setBio(req.getBio());
        if (req.getProfileImg() != null) u.setProfileImg(req.getProfileImg());
        userRepo.save(u);
        return ResponseEntity.ok(Map.of("message", "Profile updated!"));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@AuthenticationPrincipal User user) {
        if (user != null) {
            User u = userRepo.findById(user.getId()).orElse(user);
            u.setIsOnline(false);
            userRepo.save(u);
        }
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    @GetMapping("/users")
    public ResponseEntity<?> getUsers(@AuthenticationPrincipal User user,
                                      @RequestParam(required = false) String role) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        List<User> users;
        if (role != null) {
            users = userRepo.findByIdNotAndRoleOrderByNameAsc(user.getId(), User.Role.valueOf(role));
        } else {
            users = userRepo.findByIdNotOrderByNameAsc(user.getId());
        }
        return ResponseEntity.ok(users.stream().map(AuthDto.UserDto::from).collect(Collectors.toList()));
    }

    @GetMapping("/users/search")
    public ResponseEntity<?> searchUsers(@AuthenticationPrincipal User user,
                                         @RequestParam(required = false) String q) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        if (q == null || q.isBlank()) return ResponseEntity.ok(List.of());
        var users = userRepo.findByNameContainingIgnoreCaseAndIdNot(q.trim(), user.getId());
        return ResponseEntity.ok(users.stream().map(AuthDto.UserDto::from).collect(Collectors.toList()));
    }

    @GetMapping("/user/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        return userRepo.findById(id)
                .map(u -> ResponseEntity.ok((Object) AuthDto.UserDto.from(u)))
                .orElse(ResponseEntity.status(404).body(Map.of("error", "User not found")));
    }
}
