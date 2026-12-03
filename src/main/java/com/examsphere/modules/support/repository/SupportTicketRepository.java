package com.examsphere.modules.support.repository;

import com.examsphere.modules.support.entity.SupportTicket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    @EntityGraph(attributePaths = {"requester", "replies", "replies.author"})
    List<SupportTicket> findByRequesterUsernameIgnoreCaseOrderByCreatedAtDesc(String username);

    @EntityGraph(attributePaths = {"requester", "replies", "replies.author"})
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"requester", "replies", "replies.author"})
    Optional<SupportTicket> findWithRepliesById(Long id);
}
