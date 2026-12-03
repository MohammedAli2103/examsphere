package com.examsphere.unit;

import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.user.dto.ChangePasswordRequest;
import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.entity.PasswordResetToken;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.AccountStatus;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.AdminProfileRepository;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.PasswordResetTokenRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import com.examsphere.modules.user.repository.UserRepository;
import com.examsphere.modules.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AdminProfileRepository adminProfileRepository;
    @Mock
    private FacultyProfileRepository facultyProfileRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private PasswordResetTokenRepository resetTokenRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;

    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        userService = new UserService(
                userRepository,
                adminProfileRepository,
                facultyProfileRepository,
                studentProfileRepository,
                resetTokenRepository,
                passwordEncoder,
                auditService,
                notificationService
        );
    }

    @Test
    void createStudentUserEncodesPasswordAndCreatesProfile() {
        CreateUserRequest req = new CreateUserRequest(
                "alice", "alice@examsphere.edu", "Alice Student", "Secret123!",
                Role.STUDENT, "STU-100", null, 2026, null, null, null, null
        );
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("alice@examsphere.edu")).thenReturn(false);
        when(studentProfileRepository.existsByRollNumberIgnoreCase("STU-100")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = userService.createUser(req);

        assertThat(created.getUsername()).isEqualTo("alice");
        assertThat(passwordEncoder.matches("Secret123!", created.getPasswordHash())).isTrue();
        assertThat(created.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(studentProfileRepository).save(any());
        verify(auditService).log(any(), any(), any(), any());
    }

    @Test
    void createUserRejectsDuplicateUsername() {
        CreateUserRequest req = new CreateUserRequest(
                "alice", "alice@examsphere.edu", "Alice", "Secret123!",
                Role.STUDENT, null, null, null, null, null, null, null
        );
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void changePasswordValidatesCurrentPassword() {
        User user = new User("bob", "bob@examsphere.edu", "Bob", passwordEncoder.encode("OldPass123"), Role.FACULTY);
        when(userRepository.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.changePassword("bob",
                new ChangePasswordRequest("WrongPass", "NewPass123", "NewPass123")))
                .isInstanceOf(ValidationException.class);

        userService.changePassword("bob", new ChangePasswordRequest("OldPass123", "NewPass123", "NewPass123"));
        assertThat(passwordEncoder.matches("NewPass123", user.getPasswordHash())).isTrue();
    }

    @Test
    void passwordResetIssuesSingleUseTokenAndUnlocksUser() {
        User user = new User("carol", "carol@examsphere.edu", "Carol", passwordEncoder.encode("OldPass123"), Role.STUDENT);
        user.lock();
        when(userRepository.findByEmailIgnoreCase("carol@examsphere.edu")).thenReturn(Optional.of(user));

        Optional<String> rawToken = userService.initiatePasswordReset("carol@examsphere.edu");
        assertThat(rawToken).isPresent();

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(resetTokenRepository).save(tokenCaptor.capture());
        PasswordResetToken saved = tokenCaptor.getValue();
        assertThat(saved.isValidNow()).isTrue();
        assertThat(saved.getExpiresAt()).isAfter(Instant.now());

        when(resetTokenRepository.findByTokenHash(saved.getTokenHash())).thenReturn(Optional.of(saved));
        userService.completePasswordReset(rawToken.get(), "ResetPass123", "ResetPass123");

        assertThat(saved.isUsed()).isTrue();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(passwordEncoder.matches("ResetPass123", user.getPasswordHash())).isTrue();
    }
}
