package com.examsphere.modules.execution.repository;

import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.enums.AttemptStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {

    @EntityGraph(attributePaths = {"examination", "examination.subject", "examination.securityPolicy", "student", "student.user"})
    Optional<ExamAttempt> findWithDetailsById(Long id);

    Optional<ExamAttempt> findByExaminationIdAndStudentUserUsernameIgnoreCase(Long examinationId, String username);

    @EntityGraph(attributePaths = {"examination", "examination.subject"})
    List<ExamAttempt> findByStudentUserUsernameIgnoreCaseOrderByStartedAtDesc(String username);

    @EntityGraph(attributePaths = {"student", "student.user", "examination"})
    List<ExamAttempt> findByExaminationIdOrderByStartedAtDesc(Long examinationId);

    @EntityGraph(attributePaths = {"examination", "student", "student.user"})
    List<ExamAttempt> findByExaminationIdInOrderByStartedAtDesc(Collection<Long> examinationIds);

    List<ExamAttempt> findByStatusAndExpiresAtBefore(AttemptStatus status, Instant cutoff);

    long countByStatus(AttemptStatus status);
}
