package com.examsphere.modules.examsecurity.controller;

import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.repository.SecurityPolicyRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/policies")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPolicyController {

    private final SecurityPolicyRepository policyRepository;
    private final AuditService auditService;

    public AdminPolicyController(SecurityPolicyRepository policyRepository, AuditService auditService) {
        this.policyRepository = policyRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public String listPolicies(Model model) {
        model.addAttribute("policies", policyRepository.findAllByOrderByPolicyNameAsc());
        return "admin/policies";
    }

    @PostMapping
    public String createPolicy(@RequestParam String policyName,
                               @RequestParam int warningThreshold,
                               @RequestParam int autoSubmitThreshold,
                               @RequestParam(defaultValue = "false") boolean enforceFullscreen,
                               @RequestParam(defaultValue = "false") boolean trackTabSwitch,
                               @RequestParam(defaultValue = "false") boolean trackFocusLoss,
                               @RequestParam(defaultValue = "false") boolean trackCopyPaste,
                               @RequestParam(defaultValue = "false") boolean trackDevToolsSignals,
                               @RequestParam(defaultValue = "false") boolean detectRapidAnswering,
                               @RequestParam(defaultValue = "1200") long minAnswerIntervalMs,
                               @RequestParam(defaultValue = "15") int heartbeatIntervalSec,
                               @RequestParam(defaultValue = "false") boolean ipChangeAlert,
                               @RequestParam(defaultValue = "false") boolean institutionalDefault,
                               RedirectAttributes redirectAttributes) {
        if (policyRepository.existsByPolicyNameIgnoreCase(policyName.trim())) {
            throw new DuplicateResourceException("Security policy already exists: " + policyName);
        }
        if (institutionalDefault) {
            policyRepository.findFirstByInstitutionalDefaultTrue().ifPresent(p -> p.setInstitutionalDefault(false));
        }
        SecurityPolicy policy = policyRepository.save(new SecurityPolicy(
                policyName, warningThreshold, autoSubmitThreshold,
                enforceFullscreen, trackTabSwitch, trackFocusLoss,
                trackCopyPaste, trackDevToolsSignals, detectRapidAnswering,
                minAnswerIntervalMs, heartbeatIntervalSec, ipChangeAlert, institutionalDefault
        ));
        auditService.log("SECURITY_POLICY_CREATED", "SecurityPolicy", String.valueOf(policy.getId()),
                "Created policy '" + policy.getPolicyName() + "'");
        redirectAttributes.addFlashAttribute("successMessage", "Security policy saved.");
        return "redirect:/admin/policies";
    }
}
