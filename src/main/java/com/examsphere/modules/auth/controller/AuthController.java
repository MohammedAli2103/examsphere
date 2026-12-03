package com.examsphere.modules.auth.controller;

import com.examsphere.modules.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.Optional;

@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserService userService;
    private final Environment environment;

    public AuthController(UserService userService, Environment environment) {
        this.userService = userService;
        this.environment = environment;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam("email") String email,
                                        RedirectAttributes redirectAttributes) {
        Optional<String> rawToken = userService.initiatePasswordReset(email);
        redirectAttributes.addFlashAttribute("successMessage",
                "If an account matches that email address, a single-use recovery token has been issued.");
        boolean isDev = Arrays.asList(environment.getActiveProfiles()).contains("dev");
        if (isDev && rawToken.isPresent()) {
            log.info("DEV PASSWORD RESET LINK: /reset-password?token={}", rawToken.get());
            redirectAttributes.addFlashAttribute("devResetToken", rawToken.get());
        }
        return "redirect:/forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam(value = "token", required = false) String token, Model model) {
        model.addAttribute("token", token == null ? "" : token);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam("token") String token,
                                       @RequestParam("newPassword") String newPassword,
                                       @RequestParam("confirmPassword") String confirmPassword,
                                       RedirectAttributes redirectAttributes) {
        userService.completePasswordReset(token, newPassword, confirmPassword);
        redirectAttributes.addFlashAttribute("successMessage",
                "Password updated successfully. You may now sign in with your new password.");
        return "redirect:/login";
    }
}
