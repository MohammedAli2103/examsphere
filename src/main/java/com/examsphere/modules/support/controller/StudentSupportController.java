package com.examsphere.modules.support.controller;

import com.examsphere.modules.support.enums.TicketCategory;
import com.examsphere.modules.support.enums.TicketPriority;
import com.examsphere.modules.support.service.SupportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/student/support")
@PreAuthorize("hasRole('STUDENT')")
public class StudentSupportController {

    private final SupportService supportService;

    public StudentSupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping
    public String listTickets(Authentication authentication, Model model) {
        model.addAttribute("tickets", supportService.listTicketsForUser(authentication.getName()));
        model.addAttribute("categories", TicketCategory.values());
        model.addAttribute("priorities", TicketPriority.values());
        return "student/support";
    }

    @PostMapping
    public String createTicket(@RequestParam String subject,
                               @RequestParam String description,
                               @RequestParam TicketCategory category,
                               @RequestParam TicketPriority priority,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        supportService.createTicket(authentication.getName(), subject, description, category, priority);
        redirectAttributes.addFlashAttribute("successMessage", "Support request submitted.");
        return "redirect:/student/support";
    }
}
