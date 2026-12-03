package com.examsphere.modules.audit.service;

import com.examsphere.common.dto.PagedResponse;
import com.examsphere.modules.audit.entity.AuditLog;
import com.examsphere.modules.audit.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Audit logging service demonstrating method overloading for actor-inferred vs explicit audit records.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String action, String targetEntity, String targetId, String summary) {
        log(resolveCurrentUsername(), action, targetEntity, targetId, summary, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String actorUsername,
                    String action,
                    String targetEntity,
                    String targetId,
                    String summary,
                    String sourceIp) {
        String actor = (actorUsername == null || actorUsername.isBlank()) ? "SYSTEM" : actorUsername;
        AuditLog entry = new AuditLog(actor, action, targetEntity, targetId, summary, sourceIp);
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLog> searchLogs(String keyword, Pageable pageable) {
        Page<AuditLog> page = (keyword == null || keyword.isBlank())
                ? auditLogRepository.findAllByOrderByOccurredAtDesc(pageable)
                : auditLogRepository.findByActionContainingIgnoreCaseOrActorUsernameContainingIgnoreCaseOrderByOccurredAtDesc(
                        keyword.trim(), keyword.trim(), pageable);
        return PagedResponse.from(page, item -> item);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findTop10ByOrderByOccurredAtDesc();
    }

    private String resolveCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return "SYSTEM";
        }
        return auth.getName();
    }
}
