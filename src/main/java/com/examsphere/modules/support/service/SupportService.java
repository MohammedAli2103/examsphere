package com.examsphere.modules.support.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.notification.enums.NotificationType;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.support.entity.SupportTicket;
import com.examsphere.modules.support.enums.TicketCategory;
import com.examsphere.modules.support.enums.TicketPriority;
import com.examsphere.modules.support.enums.TicketStatus;
import com.examsphere.modules.support.repository.SupportTicketRepository;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SupportService {

    private final SupportTicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public SupportService(SupportTicketRepository ticketRepository,
                          UserRepository userRepository,
                          NotificationService notificationService,
                          AuditService auditService) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public SupportTicket createTicket(String username,
                                      String subject,
                                      String description,
                                      TicketCategory category,
                                      TicketPriority priority) {
        User requester = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
        SupportTicket ticket = ticketRepository.save(
                new SupportTicket(requester, subject, description, category, priority)
        );
        auditService.log(username, "SUPPORT_TICKET_CREATED", "SupportTicket", String.valueOf(ticket.getId()),
                "Created support ticket: " + ticket.getSubject(), null);
        return ticket;
    }

    @Transactional
    public void replyToTicket(Long ticketId,
                              String responderUsername,
                              String message,
                              TicketStatus nextStatus) {
        SupportTicket ticket = ticketRepository.findWithRepliesById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportTicket", ticketId));
        User responder = userRepository.findByUsernameIgnoreCase(responderUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User", responderUsername));

        ticket.addReply(responder, message, nextStatus);
        notificationService.notify(
                ticket.getRequester(),
                "Support Update: " + ticket.getSubject(),
                "A response was posted on ticket #" + ticket.getId() + " (" + ticket.getStatus() + ").",
                NotificationType.SUPPORT_UPDATE,
                "/student/support"
        );
        auditService.log(responderUsername, "SUPPORT_TICKET_UPDATED", "SupportTicket", String.valueOf(ticketId),
                "Replied and set status to " + ticket.getStatus(), null);
    }

    @Transactional(readOnly = true)
    public List<SupportTicket> listTicketsForUser(String username) {
        return ticketRepository.findByRequesterUsernameIgnoreCaseOrderByCreatedAtDesc(username);
    }

    @Transactional(readOnly = true)
    public List<SupportTicket> listAllTickets() {
        return ticketRepository.findAllByOrderByCreatedAtDesc();
    }
}
