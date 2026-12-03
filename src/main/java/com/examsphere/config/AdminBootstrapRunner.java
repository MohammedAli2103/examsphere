package com.examsphere.config;

import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.UserRepository;
import com.examsphere.modules.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Safely bootstraps the initial Administrator account on first startup when configured
 * via environment variables (EXAMSPHERE_ADMIN_USERNAME / EMAIL / PASSWORD).
 */
@Component
@Order(1)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final UserService userService;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    public AdminBootstrapRunner(UserRepository userRepository,
                                UserService userService,
                                @Value("${examsphere.bootstrap.admin-username:}") String adminUsername,
                                @Value("${examsphere.bootstrap.admin-email:}") String adminEmail,
                                @Value("${examsphere.bootstrap.admin-password:}") String adminPassword,
                                @Value("${examsphere.bootstrap.admin-full-name:Institutional Administrator}") String adminFullName) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (adminUsername.isBlank() || adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("No ADMIN account exists and EXAMSPHERE_ADMIN_* bootstrap variables are not configured. "
                    + "Set EXAMSPHERE_ADMIN_USERNAME, EXAMSPHERE_ADMIN_EMAIL, and EXAMSPHERE_ADMIN_PASSWORD to initialize.");
            return;
        }
        CreateUserRequest request = new CreateUserRequest(
                adminUsername,
                adminEmail,
                adminFullName,
                adminPassword,
                Role.ADMIN,
                "ADM-001",
                "Chief Examination Administrator",
                null,
                null,
                null,
                null,
                null
        );
        userService.createUser(request);
        log.info("Bootstrapped initial Administrator account '{}'.", adminUsername);
    }
}
