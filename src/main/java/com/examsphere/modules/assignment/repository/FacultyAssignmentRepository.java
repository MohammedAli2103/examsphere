package com.examsphere.modules.assignment.repository;

import com.examsphere.modules.assignment.entity.FacultyAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface FacultyAssignmentRepository extends JpaRepository<FacultyAssignment, Long> {

    boolean existsByFacultyIdAndSubjectIdAndSectionId(Long facultyId, Long subjectId, Long sectionId);

    boolean existsByFacultyUserUsernameIgnoreCaseAndSubjectIdAndActiveTrue(String username, Long subjectId);

    @EntityGraph(attributePaths = {"faculty", "faculty.user", "subject", "subject.semester", "subject.semester.course", "section"})
    List<FacultyAssignment> findAllByOrderByAssignedAtDesc();

    @EntityGraph(attributePaths = {"subject", "subject.semester", "subject.semester.course", "section", "faculty", "faculty.user"})
    List<FacultyAssignment> findByFacultyUserUsernameIgnoreCaseAndActiveTrue(String username);

    @EntityGraph(attributePaths = {"faculty", "faculty.user", "subject", "section"})
    List<FacultyAssignment> findBySubjectIdInAndActiveTrue(Collection<Long> subjectIds);
}
