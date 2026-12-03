package com.examsphere.modules.examsecurity.repository;

import com.examsphere.modules.examsecurity.entity.SecurityEvent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    @EntityGraph(attributePaths = {"attempt", "attempt.student", "attempt.student.user"})
    List<SecurityEvent> findByAttemptIdOrderByOccurredAtDesc(Long attemptId);

    @EntityGraph(attributePaths = {"attempt", "attempt.examination", "attempt.student", "attempt.student.user"})
    List<SecurityEvent> findTop50ByOrderByOccurredAtDesc();

    @EntityGraph(attributePaths = {"attempt", "attempt.examination", "attempt.student", "attempt.student.user"})
    List<SecurityEvent> findByAttemptExaminationIdOrderByOccurredAtDesc(Long examinationId);

    long countByWeightAppliedGreaterThan(int minWeight);
}
