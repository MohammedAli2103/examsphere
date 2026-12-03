package com.examsphere.modules.notification.repository;

import com.examsphere.modules.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientUsernameIgnoreCaseOrderByCreatedAtDesc(String username);

    List<Notification> findByRecipientUsernameIgnoreCaseAndReadFalseOrderByCreatedAtDesc(String username);

    long countByRecipientUsernameIgnoreCaseAndReadFalse(String username);

    Optional<Notification> findByIdAndRecipientUsernameIgnoreCase(Long id, String username);
}
