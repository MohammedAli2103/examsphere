package com.examsphere.modules.questionbank.repository;

import com.examsphere.modules.questionbank.entity.McqQuestion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface McqQuestionRepository extends JpaRepository<McqQuestion, Long> {

    @EntityGraph(attributePaths = {"options", "subject", "author"})
    Optional<McqQuestion> findWithOptionsById(Long id);
}
