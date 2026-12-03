package com.examsphere.modules.auth.controller;

import com.examsphere.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardRedirectController {

    @GetMapping({"/", "/dashboard"})
    public String redirectToRoleDashboard(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails details) {
            return switch (details.getRole()) {
                case ADMIN -> "redirect:/admin/dashboard";
                case FACULTY -> "redirect:/faculty/dashboard";
                case STUDENT -> "redirect:/student/dashboard";
            };
        }
        return "redirect:/login";
    }
}
