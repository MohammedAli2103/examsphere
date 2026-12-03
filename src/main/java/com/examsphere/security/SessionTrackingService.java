package com.examsphere.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Thread-safe session monitor backed by Spring Security {@link SessionRegistry}
 * for duplicate session and concurrent login detection.
 */
@Service
public class SessionTrackingService {

    private final SessionRegistry sessionRegistry;

    public SessionTrackingService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public int countActiveSessionsForUsername(String username) {
        if (username == null || username.isBlank()) {
            return 0;
        }
        return (int) sessionRegistry.getAllPrincipals().stream()
                .filter(CustomUserDetails.class::isInstance)
                .map(CustomUserDetails.class::cast)
                .filter(details -> details.getUsername().equalsIgnoreCase(username))
                .mapToLong(details -> {
                    List<SessionInformation> sessions = sessionRegistry.getAllSessions(details, false);
                    return sessions.stream().filter(s -> !s.isExpired()).count();
                })
                .sum();
    }

    public boolean hasConcurrentSessions(String username) {
        return countActiveSessionsForUsername(username) > 1;
    }
}
