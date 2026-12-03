package com.examsphere.modules.support.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.support.enums.TicketCategory;
import com.examsphere.modules.support.enums.TicketPriority;
import com.examsphere.modules.support.enums.TicketStatus;
import com.examsphere.modules.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "support_tickets")
public class SupportTicket extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @Column(name = "subject", nullable = false, length = 180)
    private String subject;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private TicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TicketStatus status = TicketStatus.OPEN;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<SupportReply> replies = new ArrayList<>();

    protected SupportTicket() {
    }

    public SupportTicket(User requester,
                         String subject,
                         String description,
                         TicketCategory category,
                         TicketPriority priority) {
        this.requester = requester;
        this.subject = subject.trim();
        this.description = description.trim();
        this.category = category;
        this.priority = priority;
        this.status = TicketStatus.OPEN;
    }

    public void addReply(User author, String message, TicketStatus nextStatus) {
        this.replies.add(new SupportReply(this, author, message));
        if (nextStatus != null) {
            this.status = nextStatus;
        }
    }

    public User getRequester() { return requester; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public TicketCategory getCategory() { return category; }
    public TicketPriority getPriority() { return priority; }
    public TicketStatus getStatus() { return status; }
    public List<SupportReply> getReplies() { return Collections.unmodifiableList(replies); }
}
