package com.examsphere.modules.user.controller;

import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.user.enums.AccountStatus;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final UserRepository userRepository;
    private final AuditService auditService;

    public AdminDashboardController(UserRepository userRepository, AuditService auditService) {
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("totalStudents", userRepository.countByRole(Role.STUDENT));
        model.addAttribute("totalFaculty", userRepository.countByRole(Role.FACULTY));
        model.addAttribute("activeUsers", userRepository.countByStatus(AccountStatus.ACTIVE));
        model.addAttribute("lockedUsers", userRepository.countByStatus(AccountStatus.LOCKED));
        model.addAttribute("recentAuditLogs", auditService.getRecentLogs());
        return "admin/dashboard";
    }
}
