package com.examsphere.modules.audit.controller;

import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.user.repository.LoginHistoryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/audit")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditController {

    private final AuditService auditService;
    private final LoginHistoryRepository loginHistoryRepository;

    public AdminAuditController(AuditService auditService, LoginHistoryRepository loginHistoryRepository) {
        this.auditService = auditService;
        this.loginHistoryRepository = loginHistoryRepository;
    }

    @GetMapping
    public String viewAuditLogs(@RequestParam(value = "q", required = false) String query,
                                @RequestParam(value = "page", defaultValue = "0") int page,
                                Model model) {
        model.addAttribute("auditPage", auditService.searchLogs(query, PageRequest.of(Math.max(page, 0), 25)));
        model.addAttribute("loginHistoryPage", loginHistoryRepository.findAllByOrderByOccurredAtDesc(PageRequest.of(0, 20)));
        model.addAttribute("query", query == null ? "" : query);
        return "admin/audit";
    }
}
