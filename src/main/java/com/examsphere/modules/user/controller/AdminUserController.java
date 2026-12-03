package com.examsphere.modules.user.controller;

import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.service.BulkUserImportService;
import com.examsphere.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;
    private final BulkUserImportService bulkUserImportService;

    public AdminUserController(UserService userService, BulkUserImportService bulkUserImportService) {
        this.userService = userService;
        this.bulkUserImportService = bulkUserImportService;
    }

    @GetMapping
    public String listUsers(@RequestParam(value = "role", required = false) Role role,
                            @RequestParam(value = "page", defaultValue = "0") int page,
                            Model model) {
        model.addAttribute("usersPage", userService.listUsers(
                role, PageRequest.of(Math.max(page, 0), 20, Sort.by(Sort.Direction.DESC, "createdAt"))));
        model.addAttribute("selectedRole", role);
        model.addAttribute("roles", Role.values());
        model.addAttribute("createUserRequest", new CreateUserRequest(
                "", "", "", "", Role.STUDENT, "", "", null, null, null, null, null));
        return "admin/users";
    }

    @PostMapping
    public String createUser(@Valid @ModelAttribute("createUserRequest") CreateUserRequest request,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/admin/users";
        }
        userService.createUser(request);
        redirectAttributes.addFlashAttribute("successMessage",
                "Created account for " + request.username() + " (" + request.role().getDisplayName() + ").");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userService.activateUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "User account activated.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        userService.deactivateUser(id, authentication.getName());
        redirectAttributes.addFlashAttribute("successMessage", "User account deactivated.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/lock")
    public String lock(@PathVariable Long id,
                       Authentication authentication,
                       RedirectAttributes redirectAttributes) {
        userService.lockUser(id, authentication.getName());
        redirectAttributes.addFlashAttribute("successMessage", "User account locked.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userService.unlockUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "User account unlocked.");
        return "redirect:/admin/users";
    }

    @PostMapping("/bulk-import")
    public String bulkImport(@RequestParam("file") MultipartFile file,
                             @RequestParam("role") Role role,
                             RedirectAttributes redirectAttributes) {
        BulkUserImportService.BulkImportReport report = bulkUserImportService.importUsers(file, role);
        redirectAttributes.addFlashAttribute("successMessage",
                "Bulk import completed: " + report.createdCount() + " created, " + report.skippedCount() + " skipped.");
        if (!report.errors().isEmpty()) {
            redirectAttributes.addFlashAttribute("warningMessage", String.join(" | ", report.errors()));
        }
        return "redirect:/admin/users";
    }
}
