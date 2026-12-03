package com.examsphere.modules.auth.controller;

import com.examsphere.modules.user.dto.ChangePasswordRequest;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.repository.LoginHistoryRepository;
import com.examsphere.modules.user.service.UserService;
import com.examsphere.security.SessionTrackingService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
public class AccountProfileController {

    private final UserService userService;
    private final LoginHistoryRepository loginHistoryRepository;
    private final SessionTrackingService sessionTrackingService;

    public AccountProfileController(UserService userService,
                                    LoginHistoryRepository loginHistoryRepository,
                                    SessionTrackingService sessionTrackingService) {
        this.userService = userService;
        this.loginHistoryRepository = loginHistoryRepository;
        this.sessionTrackingService = sessionTrackingService;
    }

    @GetMapping("/profile")
    public String profilePage(Authentication authentication, Model model) {
        User user = userService.getByUsername(authentication.getName());
        model.addAttribute("user", user);
        model.addAttribute("institutionalCode", userService.resolveInstitutionalCode(user));
        model.addAttribute("loginHistory",
                loginHistoryRepository.findTop15ByUsernameIgnoreCaseOrderByOccurredAtDesc(user.getUsername()));
        model.addAttribute("activeSessionsCount",
                sessionTrackingService.countActiveSessionsForUsername(user.getUsername()));
        if (!model.containsAttribute("changePasswordRequest")) {
            model.addAttribute("changePasswordRequest", new ChangePasswordRequest("", "", ""));
        }
        return "account/profile";
    }

    @PostMapping("/change-password")
    public String changePassword(@Valid @ModelAttribute("changePasswordRequest") ChangePasswordRequest request,
                                 BindingResult bindingResult,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/account/profile";
        }
        userService.changePassword(authentication.getName(), request);
        redirectAttributes.addFlashAttribute("successMessage", "Your password has been updated.");
        return "redirect:/account/profile";
    }
}
