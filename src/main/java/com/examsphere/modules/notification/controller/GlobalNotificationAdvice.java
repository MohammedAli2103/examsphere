package com.examsphere.modules.notification.controller;

import com.examsphere.modules.notification.service.NotificationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalNotificationAdvice {

    private final ObjectProvider<NotificationService> notificationServiceProvider;

    public GlobalNotificationAdvice(ObjectProvider<NotificationService> notificationServiceProvider) {
        this.notificationServiceProvider = notificationServiceProvider;
    }

    @ModelAttribute("unreadNotificationCount")
    public long populateUnreadCount(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return 0L;
        }
        NotificationService service = notificationServiceProvider.getIfAvailable();
        return service == null ? 0L : service.getUnreadCount(authentication.getName());
    }
}
