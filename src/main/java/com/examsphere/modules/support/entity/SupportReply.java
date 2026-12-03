package com.examsphere.modules.support.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "support_replies")
public class SupportReply extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    protected SupportReply() {
    }

    public SupportReply(SupportTicket ticket, User author, String message) {
        this.ticket = ticket;
        this.author = author;
        this.message = message.trim();
    }

    public SupportTicket getTicket() { return ticket; }
    public User getAuthor() { return author; }
    public String getMessage() { return message; }
}
