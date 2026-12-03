package com.examsphere.modules.enrollment.service;

import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.enrollment.entity.StudentEnrollment;
import com.examsphere.modules.enrollment.enums.EnrollmentStatus;
import com.examsphere.modules.enrollment.repository.StudentEnrollmentRepository;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentEnrollmentService {

    private final StudentEnrollmentRepository enrollmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final SubjectRepository subjectRepository;
    private final AuditService auditService;

    public StudentEnrollmentService(StudentEnrollmentRepository enrollmentRepository,
                                    StudentProfileRepository studentProfileRepository,
                                    SubjectRepository subjectRepository,
                                    AuditService auditService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.subjectRepository = subjectRepository;
        this.auditService = auditService;
    }

    @Transactional
    public StudentEnrollment enrollStudent(Long studentId, Long subjectId) {
        if (enrollmentRepository.existsByStudentIdAndSubjectId(studentId, subjectId)) {
            throw new DuplicateResourceException("Student is already enrolled in this subject.");
        }
        StudentProfile student = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", studentId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));

        StudentEnrollment enrollment = enrollmentRepository.save(new StudentEnrollment(student, subject));
        auditService.log("STUDENT_ENROLLED", "StudentEnrollment", String.valueOf(enrollment.getId()),
                "Enrolled " + student.getRollNumber() + " in " + subject.getCode());
        return enrollment;
    }

    @Transactional
    public int enrollSectionInSubject(Long sectionId, Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        List<StudentProfile> students = studentProfileRepository.findBySectionIdOrderByRollNumberAsc(sectionId);
        int enrolledCount = 0;
        for (StudentProfile student : students) {
            if (!enrollmentRepository.existsByStudentIdAndSubjectId(student.getId(), subject.getId())) {
                enrollmentRepository.save(new StudentEnrollment(student, subject));
                enrolledCount++;
            }
        }
        auditService.log("SECTION_BULK_ENROLLED", "Subject", String.valueOf(subjectId),
                "Enrolled " + enrolledCount + " students from section #" + sectionId + " into " + subject.getCode());
        return enrolledCount;
    }

    @Transactional
    public void toggleEnrollmentStatus(Long enrollmentId) {
        StudentEnrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentEnrollment", enrollmentId));
        if (enrollment.getStatus() == EnrollmentStatus.ACTIVE) {
            enrollment.drop();
        } else {
            enrollment.activate();
        }
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollment> listAllEnrollments() {
        return enrollmentRepository.findAllByOrderByEnrolledAtDesc();
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollment> listActiveEnrollmentsForStudent(String username) {
        return enrollmentRepository.findByStudentUserUsernameIgnoreCaseAndStatus(username, EnrollmentStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public List<StudentEnrollment> listActiveEnrollmentsForSubjects(List<Long> subjectIds) {
        if (subjectIds.isEmpty()) {
            return List.of();
        }
        return enrollmentRepository.findBySubjectIdInAndStatus(subjectIds, EnrollmentStatus.ACTIVE);
    }
}
