package com.examsphere.security;

import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.modules.assignment.repository.FacultyAssignmentRepository;
import com.examsphere.modules.enrollment.enums.EnrollmentStatus;
import com.examsphere.modules.enrollment.repository.StudentEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enforces backend resource ownership for Faculty subject assignments and Student enrollments.
 */
@Service
public class OwnershipGuardService {

    private final FacultyAssignmentRepository facultyAssignmentRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;

    public OwnershipGuardService(FacultyAssignmentRepository facultyAssignmentRepository,
                                 StudentEnrollmentRepository studentEnrollmentRepository) {
        this.facultyAssignmentRepository = facultyAssignmentRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
    }

    @Transactional(readOnly = true)
    public void requireFacultySubjectAccess(String username, Long subjectId) {
        boolean assigned = facultyAssignmentRepository
                .existsByFacultyUserUsernameIgnoreCaseAndSubjectIdAndActiveTrue(username, subjectId);
        if (!assigned) {
            throw new UnauthorizedAccessException(
                    "You are not assigned to subject #" + subjectId + ".");
        }
    }

    @Transactional(readOnly = true)
    public void requireStudentEnrollment(String username, Long subjectId) {
        boolean enrolled = studentEnrollmentRepository
                .existsByStudentUserUsernameIgnoreCaseAndSubjectIdAndStatus(
                        username, subjectId, EnrollmentStatus.ACTIVE);
        if (!enrolled) {
            throw new UnauthorizedAccessException(
                    "You are not enrolled in subject #" + subjectId + ".");
        }
    }
}
