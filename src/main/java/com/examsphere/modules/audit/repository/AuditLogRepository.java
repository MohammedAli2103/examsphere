package com.examsphere.modules.audit.repository;

import com.examsphere.modules.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findAllByOrderByOccurredAtDesc(Pageable pageable);

    Page<AuditLog> findByActionContainingIgnoreCaseOrActorUsernameContainingIgnoreCaseOrderByOccurredAtDesc(
            String action, String actorUsername, Pageable pageable);

    List<AuditLog> findTop10ByOrderByOccurredAtDesc();
}
