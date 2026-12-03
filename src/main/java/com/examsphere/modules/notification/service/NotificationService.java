package com.examsphere.modules.notification.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.modules.notification.entity.Notification;
import com.examsphere.modules.notification.enums.NotificationType;
import com.examsphere.modules.notification.repository.NotificationRepository;
import com.examsphere.modules.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

/**
 * In-application notification service demonstrating method overloading for single vs bulk delivery.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public Notification notify(User recipient,
                               String title,
                               String message,
                               NotificationType type,
                               String actionUrl) {
        Notification notification = new Notification(recipient, title, message, type, actionUrl);
        return notificationRepository.save(notification);
    }

    @Transactional
    public void notify(Collection<User> recipients,
                       String title,
                       String message,
                       NotificationType type,
                       String actionUrl) {
        List<Notification> batch = recipients.stream()
                .map(user -> new Notification(user, title, message, type, actionUrl))
                .toList();
        notificationRepository.saveAll(batch);
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(String username) {
        return notificationRepository.findByRecipientUsernameIgnoreCaseOrderByCreatedAtDesc(username);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String username) {
        if (username == null || username.isBlank()) {
            return 0L;
        }
        return notificationRepository.countByRecipientUsernameIgnoreCaseAndReadFalse(username);
    }

    @Transactional
    public void markAsRead(Long notificationId, String username) {
        Notification notification = notificationRepository
                .findByIdAndRecipientUsernameIgnoreCase(notificationId, username)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        notification.markRead();
    }

    @Transactional
    public void markAllAsRead(String username) {
        List<Notification> unread = notificationRepository
                .findByRecipientUsernameIgnoreCaseAndReadFalseOrderByCreatedAtDesc(username);
        unread.forEach(Notification::markRead);
    }
}
