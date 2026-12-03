package com.examsphere.modules.paperbuilder.repository;

import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionPaperRepository extends JpaRepository<QuestionPaper, Long> {

    @EntityGraph(attributePaths = {"subject", "createdByFaculty"})
    List<QuestionPaper> findBySubjectIdInOrderByCreatedAtDesc(Collection<Long> subjectIds);

    @EntityGraph(attributePaths = {"subject", "createdByFaculty", "items", "items.question"})
    Optional<QuestionPaper> findWithItemsById(Long id);

    List<QuestionPaper> findBySubjectIdAndFinalizedTrueOrderByCreatedAtDesc(Long subjectId);
}
