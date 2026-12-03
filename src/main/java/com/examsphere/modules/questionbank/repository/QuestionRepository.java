package com.examsphere.modules.questionbank.repository;

import com.examsphere.modules.questionbank.entity.Question;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @EntityGraph(attributePaths = {"subject", "author"})
    List<Question> findBySubjectIdOrderByCreatedAtDesc(Long subjectId);

    @EntityGraph(attributePaths = {"subject", "author"})
    List<Question> findBySubjectIdInOrderByCreatedAtDesc(Collection<Long> subjectIds);

    @EntityGraph(attributePaths = {"subject", "author"})
    List<Question> findBySubjectIdAndActiveTrueOrderByTopicAsc(Long subjectId);

    @EntityGraph(attributePaths = {"subject", "author"})
    Optional<Question> findWithSubjectById(Long id);

    long countByAuthorUserUsernameIgnoreCase(String username);
}
