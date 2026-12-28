package com.healthtracker.api.service;

import com.healthtracker.api.dto.LoginRequest;
import com.healthtracker.api.dto.LoginResponse;
import com.healthtracker.api.dto.RegisterRequest;
import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.User;
import com.healthtracker.api.repository.UserRepository;
import com.healthtracker.api.security.JwtTokenProvider;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

// UC1.1 Register and Log In
@Service
@RequiredArgsConstructor
public class AuthService {
    static final int MIN_PASSWORD_LENGTH = 6; // same as the register page

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditService auditService;

    @PostConstruct
    public void init() {
        if (!userRepository.findByEmail("admin@admin.com").isPresent()) {
            User admin = new User();
            admin.setEmail("admin@admin.com");
            admin.setPassword(passwordEncoder.encode("admin"));
            admin.setRole("ADMIN");
            admin.setStatus("active");
            admin.setLastActive(LocalDateTime.now());
            userRepository.save(admin);
        }
    }

    public LoginResponse login(LoginRequest request) {
        User user = checkPassword(request);
        if ("ADMIN".equals(user.getRole())) {
            throw loginFailed(request.getEmail(), "Admin used the normal login", "Please use the admin login");
        }
        return logIn(user);
    }

    public LoginResponse adminLogin(LoginRequest request) {
        User user = checkPassword(request);
        if (!"ADMIN".equals(user.getRole())) {
            throw loginFailed(request.getEmail(), "Not an admin", "Not authorized");
        }
        if (!"admin".equals(request.getAdminCode())) {
            throw loginFailed(request.getEmail(), "Wrong admin access code", "Invalid admin access code");
        }
        return logIn(user);
    }

    public User register(RegisterRequest request) {
        if (isBlank(request.getFirstName()) || isBlank(request.getLastName()) || isBlank(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name and email are required");
        }
        checkNewPassword(request.getPassword(), request.getConfirmPassword());

        String email = request.getEmail().trim();
        if (userRepository.findByTypedEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");
        user.setStatus("active");
        user.setLastActive(LocalDateTime.now());
        userRepository.save(user);

        auditService.record(AuditAction.REGISTER, user.getEmail(), user.getEmail(), "New member");
        return user;
    }

    static void checkNewPassword(String password, String confirmPassword) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (!password.equals(confirmPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Passwords do not match");
        }
    }

    private User checkPassword(LoginRequest request) {
        User user = userRepository.findByTypedEmail(request.getEmail()).orElse(null);
        if (user == null || request.getPassword() == null
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw loginFailed(request.getEmail(), "Wrong email or password", "Invalid email or password");
        }
        return user;
    }

    private LoginResponse logIn(User user) {
        // Checked after the password, so a stranger cannot find out that an account is suspended
        if (user.isSuspended()) {
            auditService.record(AuditAction.LOGIN_BLOCKED, user.getEmail(), user.getEmail(), "Account is suspended");
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is suspended. Please contact an admin.");
        }
        user.setLastActive(LocalDateTime.now());
        userRepository.save(user);
        auditService.record(AuditAction.LOGIN, user.getEmail(), user.getEmail(), "Logged in as " + user.getRole());
        return new LoginResponse(jwtTokenProvider.generateToken(user), user.getRole());
    }

    private ResponseStatusException loginFailed(String email, String detail, String message) {
        auditService.record(AuditAction.LOGIN_FAILED, email, email, detail);
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
