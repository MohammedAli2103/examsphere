package com.examsphere.modules.execution.repository;

import com.examsphere.modules.execution.entity.StudentAnswer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentAnswerRepository extends JpaRepository<StudentAnswer, Long> {

    @EntityGraph(attributePaths = {"question", "selectedOptionIds"})
    List<StudentAnswer> findByAttemptId(Long attemptId);

    Optional<StudentAnswer> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);

    long countByAttemptIdAndEvaluatedFalse(Long attemptId);
}
