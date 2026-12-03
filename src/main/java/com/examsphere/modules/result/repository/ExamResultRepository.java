package com.examsphere.modules.result.repository;

import com.examsphere.modules.result.entity.ExamResult;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    @EntityGraph(attributePaths = {"attempt", "attempt.examination", "attempt.examination.subject", "attempt.student", "attempt.student.user"})
    Optional<ExamResult> findByAttemptId(Long attemptId);

    @EntityGraph(attributePaths = {"attempt", "attempt.examination", "attempt.examination.subject", "attempt.student", "attempt.student.user"})
    List<ExamResult> findByAttemptExaminationIdOrderByTotalObtainedMarksDesc(Long examinationId);

    @EntityGraph(attributePaths = {"attempt", "attempt.examination", "attempt.examination.subject"})
    List<ExamResult> findByAttemptStudentUserUsernameIgnoreCaseAndPublishedTrueOrderByPublishedAtDesc(String username);

    @EntityGraph(attributePaths = {"attempt", "attempt.examination", "attempt.examination.subject", "attempt.student", "attempt.student.user"})
    List<ExamResult> findByPublishedTrueOrderByPublishedAtDesc();
}
