package com.examsphere.modules.support.controller;

import com.examsphere.modules.support.enums.TicketStatus;
import com.examsphere.modules.support.service.SupportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/support")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSupportController {

    private final SupportService supportService;

    public AdminSupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping
    public String supportDesk(Model model) {
        model.addAttribute("tickets", supportService.listAllTickets());
        model.addAttribute("statuses", TicketStatus.values());
        return "admin/support";
    }

    @PostMapping("/{ticketId}/reply")
    public String reply(@PathVariable Long ticketId,
                        @RequestParam String message,
                        @RequestParam TicketStatus status,
                        Authentication authentication,
                        RedirectAttributes redirectAttributes) {
        supportService.replyToTicket(ticketId, authentication.getName(), message, status);
        redirectAttributes.addFlashAttribute("successMessage", "Ticket response posted.");
        return "redirect:/admin/support";
    }
}
