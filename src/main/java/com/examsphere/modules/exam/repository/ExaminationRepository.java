package com.examsphere.modules.exam.repository;

import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.ExamStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {

    @EntityGraph(attributePaths = {"subject", "questionPaper", "securityPolicy", "createdByFaculty"})
    List<Examination> findBySubjectIdInOrderByWindowStartDesc(Collection<Long> subjectIds);

    @EntityGraph(attributePaths = {"subject", "questionPaper", "securityPolicy", "createdByFaculty"})
    List<Examination> findBySubjectIdInAndStatusInOrderByWindowStartAsc(
            Collection<Long> subjectIds, Collection<ExamStatus> statuses);

    @EntityGraph(attributePaths = {"subject", "questionPaper", "questionPaper.items", "questionPaper.items.question", "securityPolicy", "createdByFaculty"})
    Optional<Examination> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"subject", "questionPaper", "securityPolicy", "createdByFaculty"})
    List<Examination> findAllByOrderByWindowStartDesc();

    long countByStatusIn(Collection<ExamStatus> statuses);
}
