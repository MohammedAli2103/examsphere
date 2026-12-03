package com.examsphere.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Directs authenticated users to their respective role portal after login.
 */
@Component
public class RoleBasedAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        if (authentication.getPrincipal() instanceof CustomUserDetails details) {
            String targetUrl = switch (details.getRole()) {
                case ADMIN -> "/admin/dashboard";
                case FACULTY -> "/faculty/dashboard";
                case STUDENT -> "/student/dashboard";
            };
            getRedirectStrategy().sendRedirect(request, response, targetUrl);
            return;
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
