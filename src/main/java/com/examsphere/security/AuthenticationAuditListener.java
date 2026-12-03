package com.examsphere.security;

import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.user.entity.LoginHistory;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.repository.LoginHistoryRepository;
import com.examsphere.modules.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Captures login successes/failures for security auditing and automatic brute-force account locking.
 */
@Component
public class AuthenticationAuditListener {

    private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final AuditService auditService;

    public AuthenticationAuditListener(UserRepository userRepository,
                                       LoginHistoryRepository loginHistoryRepository,
                                       AuditService auditService) {
        this.userRepository = userRepository;
        this.loginHistoryRepository = loginHistoryRepository;
        this.auditService = auditService;
    }

    @EventListener
    @Transactional
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        String username = event.getAuthentication().getName();
        String ip = extractIp(event.getAuthentication().getDetails());
        String sessionId = extractSessionId(event.getAuthentication().getDetails());
        String userAgent = extractUserAgent();

        userRepository.findByUsernameIgnoreCase(username).ifPresent(User::recordSuccessfulLogin);
        loginHistoryRepository.save(new LoginHistory(username, true, ip, userAgent, sessionId, null));
        auditService.log(username, "LOGIN_SUCCESS", "User", username, "Authenticated successfully", ip);
    }

    @EventListener
    @Transactional
    public void onAuthenticationFailure(AuthenticationFailureBadCredentialsEvent event) {
        String username = String.valueOf(event.getAuthentication().getPrincipal());
        String ip = extractIp(event.getAuthentication().getDetails());
        String userAgent = extractUserAgent();

        userRepository.findByUsernameIgnoreCase(username).ifPresent(user -> {
            user.recordFailedLogin(MAX_FAILED_LOGIN_ATTEMPTS);
            if (!user.isAccountNonLocked()) {
                auditService.log(username, "ACCOUNT_LOCKED", "User", username,
                        "Account locked after " + MAX_FAILED_LOGIN_ATTEMPTS + " failed attempts", ip);
            }
        });

        loginHistoryRepository.save(new LoginHistory(username, false, ip, userAgent, null, "Bad credentials"));
        auditService.log(username, "LOGIN_FAILURE", "User", username, "Failed login attempt", ip);
    }

    private String extractIp(Object details) {
        if (details instanceof WebAuthenticationDetails webDetails) {
            return webDetails.getRemoteAddress();
        }
        return null;
    }

    private String extractSessionId(Object details) {
        if (details instanceof WebAuthenticationDetails webDetails) {
            return webDetails.getSessionId();
        }
        return null;
    }

    private String extractUserAgent() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String ua = req.getHeader("User-Agent");
            return ua != null && ua.length() > 250 ? ua.substring(0, 250) : ua;
        }
        return null;
    }
}
