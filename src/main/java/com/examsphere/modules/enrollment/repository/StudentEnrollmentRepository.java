package com.examsphere.modules.enrollment.repository;

import com.examsphere.modules.enrollment.entity.StudentEnrollment;
import com.examsphere.modules.enrollment.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentEnrollmentRepository extends JpaRepository<StudentEnrollment, Long> {

    boolean existsByStudentIdAndSubjectId(Long studentId, Long subjectId);

    boolean existsByStudentUserUsernameIgnoreCaseAndSubjectIdAndStatus(String username, Long subjectId, EnrollmentStatus status);

    Optional<StudentEnrollment> findByStudentIdAndSubjectId(Long studentId, Long subjectId);

    @EntityGraph(attributePaths = {"student", "student.user", "subject", "subject.semester", "subject.semester.course"})
    List<StudentEnrollment> findAllByOrderByEnrolledAtDesc();

    @EntityGraph(attributePaths = {"subject", "subject.semester", "subject.semester.course", "student", "student.user"})
    List<StudentEnrollment> findByStudentUserUsernameIgnoreCaseAndStatus(String username, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student", "student.user", "subject"})
    List<StudentEnrollment> findBySubjectIdInAndStatus(Collection<Long> subjectIds, EnrollmentStatus status);

    @EntityGraph(attributePaths = {"student", "student.user"})
    List<StudentEnrollment> findBySubjectIdAndStatus(Long subjectId, EnrollmentStatus status);
}
