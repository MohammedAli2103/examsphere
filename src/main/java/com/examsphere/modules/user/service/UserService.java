package com.examsphere.modules.user.service;

import com.examsphere.common.dto.PagedResponse;
import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.notification.enums.NotificationType;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.user.dto.ChangePasswordRequest;
import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.dto.UserSummaryDto;
import com.examsphere.modules.user.entity.AdminProfile;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.PasswordResetToken;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.AdminProfileRepository;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.PasswordResetTokenRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import com.examsphere.modules.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.Year;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class UserService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(30);

    private final UserRepository userRepository;
    private final AdminProfileRepository adminProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public UserService(UserRepository userRepository,
                       AdminProfileRepository adminProfileRepository,
                       FacultyProfileRepository facultyProfileRepository,
                       StudentProfileRepository studentProfileRepository,
                       PasswordResetTokenRepository resetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.adminProfileRepository = adminProfileRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public User createUser(CreateUserRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateResourceException("Username already exists: " + normalizedUsername);
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Email already registered: " + normalizedEmail);
        }

        User user = new User(
                normalizedUsername,
                normalizedEmail,
                request.fullName(),
                passwordEncoder.encode(request.password()),
                request.role()
        );
        user = userRepository.save(user);

        createProfileForRole(user, request);

        auditService.log("USER_CREATED", "User", String.valueOf(user.getId()),
                "Created " + request.role().name() + " account: " + user.getUsername());
        notificationService.notify(
                user,
                "Welcome to ExamSphere",
                "Your " + request.role().getDisplayName() + " account has been provisioned.",
                NotificationType.ANNOUNCEMENT,
                "/account/profile"
        );
        return user;
    }

    private void createProfileForRole(User user, CreateUserRequest request) {
        String code = (request.institutionalCode() == null || request.institutionalCode().isBlank())
                ? generateCodePrefix(request.role()) + user.getId()
                : request.institutionalCode().trim().toUpperCase();

        switch (request.role()) {
            case ADMIN -> {
                if (adminProfileRepository.existsByAdminCodeIgnoreCase(code)) {
                    throw new DuplicateResourceException("Admin code already exists: " + code);
                }
                adminProfileRepository.save(new AdminProfile(user, code,
                        request.designation() != null ? request.designation() : "System Administrator"));
            }
            case FACULTY -> {
                if (facultyProfileRepository.existsByEmployeeCodeIgnoreCase(code)) {
                    throw new DuplicateResourceException("Employee code already exists: " + code);
                }
                FacultyProfile profile = new FacultyProfile(
                        user,
                        code,
                        request.designation() != null ? request.designation() : "Assistant Professor",
                        request.departmentId()
                );
                facultyProfileRepository.save(profile);
            }
            case STUDENT -> {
                if (studentProfileRepository.existsByRollNumberIgnoreCase(code)) {
                    throw new DuplicateResourceException("Roll number already exists: " + code);
                }
                int year = request.admissionYear() != null ? request.admissionYear() : Year.now().getValue();
                StudentProfile profile = new StudentProfile(user, code, year);
                profile.setDepartmentId(request.departmentId());
                profile.setCourseId(request.courseId());
                profile.setSemesterId(request.semesterId());
                profile.setSectionId(request.sectionId());
                studentProfileRepository.save(profile);
            }
        }
    }

    private String generateCodePrefix(Role role) {
        return switch (role) {
            case ADMIN -> "ADM-";
            case FACULTY -> "FAC-";
            case STUDENT -> "STU-";
        };
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserSummaryDto> listUsers(Role roleFilter, Pageable pageable) {
        Page<User> page = roleFilter == null
                ? userRepository.findAll(pageable)
                : userRepository.findByRole(roleFilter, pageable);
        return PagedResponse.from(page, user -> UserSummaryDto.from(user, resolveInstitutionalCode(user)));
    }

    @Transactional(readOnly = true)
    public User getByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    @Transactional
    public void activateUser(Long userId) {
        User user = getById(userId);
        user.activate();
        auditService.log("USER_ACTIVATED", "User", String.valueOf(userId), "Activated user: " + user.getUsername());
    }

    @Transactional
    public void deactivateUser(Long userId, String actingAdminUsername) {
        User user = getById(userId);
        if (user.getUsername().equalsIgnoreCase(actingAdminUsername)) {
            throw new ValidationException("Administrators cannot deactivate their own active account.");
        }
        user.deactivate();
        auditService.log("USER_DEACTIVATED", "User", String.valueOf(userId), "Deactivated user: " + user.getUsername());
    }

    @Transactional
    public void lockUser(Long userId, String actingAdminUsername) {
        User user = getById(userId);
        if (user.getUsername().equalsIgnoreCase(actingAdminUsername)) {
            throw new ValidationException("Administrators cannot lock their own active account.");
        }
        user.lock();
        auditService.log("USER_LOCKED", "User", String.valueOf(userId), "Locked user: " + user.getUsername());
    }

    @Transactional
    public void unlockUser(Long userId) {
        User user = getById(userId);
        user.unlock();
        auditService.log("USER_UNLOCKED", "User", String.valueOf(userId), "Unlocked user: " + user.getUsername());
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ValidationException("New password and confirmation do not match.");
        }
        User user = getByUsername(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        user.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
        auditService.log(username, "PASSWORD_CHANGED", "User", String.valueOf(user.getId()),
                "User changed account password", null);
    }

    @Transactional
    public Optional<String> initiatePasswordReset(String email) {
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email.trim());
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }
        User user = userOpt.get();
        resetTokenRepository.deleteByUserId(user.getId());

        byte[] rawBytes = new byte[32];
        SECURE_RANDOM.nextBytes(rawBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);
        String tokenHash = sha256Hex(rawToken);

        PasswordResetToken resetToken = new PasswordResetToken(tokenHash, user, Instant.now().plus(RESET_TOKEN_TTL));
        resetTokenRepository.save(resetToken);

        auditService.log(user.getUsername(), "PASSWORD_RESET_REQUESTED", "User", String.valueOf(user.getId()),
                "Issued single-use password reset token", null);
        return Optional.of(rawToken);
    }

    @Transactional
    public void completePasswordReset(String rawToken, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new ValidationException("New password and confirmation do not match.");
        }
        String tokenHash = sha256Hex(rawToken);
        PasswordResetToken token = resetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ValidationException("Invalid or expired password reset token."));
        if (!token.isValidNow()) {
            throw new ValidationException("Password reset token has expired or already been used.");
        }
        User user = token.getUser();
        user.updatePasswordHash(passwordEncoder.encode(newPassword));
        user.unlock();
        token.markUsed();

        auditService.log(user.getUsername(), "PASSWORD_RESET_COMPLETED", "User", String.valueOf(user.getId()),
                "Password reset completed via verified token", null);
    }

    @Transactional(readOnly = true)
    public String resolveInstitutionalCode(User user) {
        return switch (user.getRole()) {
            case ADMIN -> adminProfileRepository.findByUserId(user.getId())
                    .map(AdminProfile::getDisplayIdentifier).orElse("N/A");
            case FACULTY -> facultyProfileRepository.findByUserId(user.getId())
                    .map(FacultyProfile::getDisplayIdentifier).orElse("N/A");
            case STUDENT -> studentProfileRepository.findByUserId(user.getId())
                    .map(StudentProfile::getDisplayIdentifier).orElse("N/A");
        };
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
