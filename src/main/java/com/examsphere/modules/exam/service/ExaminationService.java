package com.examsphere.modules.exam.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.enrollment.entity.StudentEnrollment;
import com.examsphere.modules.enrollment.enums.EnrollmentStatus;
import com.examsphere.modules.enrollment.repository.StudentEnrollmentRepository;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.enums.ExamStatus;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.repository.SecurityPolicyRepository;
import com.examsphere.modules.notification.enums.NotificationType;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.paperbuilder.repository.QuestionPaperRepository;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import com.examsphere.security.OwnershipGuardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class ExaminationService {

    private final ExaminationRepository examinationRepository;
    private final QuestionPaperRepository paperRepository;
    private final SecurityPolicyRepository policyRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentEnrollmentRepository enrollmentRepository;
    private final FacultyAssignmentService assignmentService;
    private final OwnershipGuardService ownershipGuard;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ExaminationService(ExaminationRepository examinationRepository,
                              QuestionPaperRepository paperRepository,
                              SecurityPolicyRepository policyRepository,
                              FacultyProfileRepository facultyProfileRepository,
                              StudentProfileRepository studentProfileRepository,
                              StudentEnrollmentRepository enrollmentRepository,
                              FacultyAssignmentService assignmentService,
                              OwnershipGuardService ownershipGuard,
                              NotificationService notificationService,
                              AuditService auditService) {
        this.examinationRepository = examinationRepository;
        this.paperRepository = paperRepository;
        this.policyRepository = policyRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assignmentService = assignmentService;
        this.ownershipGuard = ownershipGuard;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public Examination createExamination(String facultyUsername,
                                         String title,
                                         Long paperId,
                                         Long securityPolicyId,
                                         LocalDateTime startLocal,
                                         LocalDateTime endLocal,
                                         int durationMinutes,
                                         BigDecimal passingMarks,
                                         boolean negativeMarkingEnabled,
                                         boolean randomizeQuestions,
                                         String instructions,
                                         EligibilityType eligibilityType,
                                         Long eligibleSectionId) {
        QuestionPaper paper = paperRepository.findWithItemsById(paperId)
                .orElseThrow(() -> new ResourceNotFoundException("QuestionPaper", paperId));
        if (!paper.isFinalized()) {
            throw new ValidationException("Only finalized question papers can be scheduled into an examination.");
        }
        Subject subject = paper.getSubject();
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, subject.getId());

        FacultyProfile faculty = facultyProfileRepository.findByUserUsernameIgnoreCase(facultyUsername)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyProfile", facultyUsername));
        SecurityPolicy policy = resolvePolicy(securityPolicyId);

        ZoneId zone = ZoneId.systemDefault();
        Instant windowStart = startLocal.atZone(zone).toInstant();
        Instant windowEnd = endLocal.atZone(zone).toInstant();

        if (eligibilityType == EligibilityType.SECTION_ONLY && eligibleSectionId == null) {
            throw new ValidationException("Eligible section must be selected for section-restricted examinations.");
        }

        Examination exam = new Examination(
                title, subject, paper, faculty, policy,
                windowStart, windowEnd, durationMinutes, passingMarks,
                negativeMarkingEnabled, randomizeQuestions, instructions,
                eligibilityType, eligibleSectionId
        );
        Examination saved = examinationRepository.save(exam);
        auditService.log(facultyUsername, "EXAM_CREATED", "Examination", String.valueOf(saved.getId()),
                "Created examination '" + saved.getTitle() + "'", null);
        return saved;
    }

    @Transactional
    public void publishExamination(String facultyUsername, Long examId) {
        Examination exam = getOwnedExam(facultyUsername, examId);
        exam.publish();

        List<User> eligibleStudents = enrollmentRepository
                .findBySubjectIdAndStatus(exam.getSubject().getId(), EnrollmentStatus.ACTIVE).stream()
                .map(StudentEnrollment::getStudent)
                .filter(st -> exam.getEligibilityType() == EligibilityType.ALL_ENROLLED
                        || (exam.getEligibleSectionId() != null && exam.getEligibleSectionId().equals(st.getSectionId())))
                .map(StudentProfile::getUser)
                .toList();

        if (!eligibleStudents.isEmpty()) {
            notificationService.notify(
                    eligibleStudents,
                    "New Examination Published: " + exam.getTitle(),
                    "Scheduled for " + exam.getSubject().getCode() + " (" + exam.getDurationMinutes() + " mins).",
                    NotificationType.EXAM_PUBLISHED,
                    "/student/exams"
            );
        }

        auditService.log(facultyUsername, "EXAM_PUBLISHED", "Examination", String.valueOf(examId),
                "Published examination '" + exam.getTitle() + "' directly by faculty", null);
    }

    @Transactional(readOnly = true)
    public Examination getOwnedExam(String facultyUsername, Long examId) {
        Examination exam = examinationRepository.findWithDetailsById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination", examId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, exam.getSubject().getId());
        return exam;
    }

    @Transactional(readOnly = true)
    public List<Examination> listFacultyExams(String facultyUsername) {
        List<Long> subjectIds = assignmentService.getAssignedSubjectsForFaculty(facultyUsername)
                .stream().map(Subject::getId).toList();
        if (subjectIds.isEmpty()) {
            return List.of();
        }
        return examinationRepository.findBySubjectIdInOrderByWindowStartDesc(subjectIds);
    }

    @Transactional(readOnly = true)
    public List<Examination> listEligibleExamsForStudent(String studentUsername) {
        StudentProfile student = studentProfileRepository.findByUserUsernameIgnoreCase(studentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", studentUsername));
        List<Long> enrolledSubjectIds = enrollmentRepository
                .findByStudentUserUsernameIgnoreCaseAndStatus(studentUsername, EnrollmentStatus.ACTIVE)
                .stream()
                .map(e -> e.getSubject().getId())
                .toList();
        if (enrolledSubjectIds.isEmpty()) {
            return List.of();
        }
        List<Examination> candidates = examinationRepository.findBySubjectIdInAndStatusInOrderByWindowStartAsc(
                enrolledSubjectIds,
                List.of(ExamStatus.PUBLISHED, ExamStatus.COMPLETED, ExamStatus.RESULTS_PUBLISHED)
        );
        return candidates.stream()
                .filter(exam -> isStudentEligible(student, exam))
                .toList();
    }

    public boolean isStudentEligible(StudentProfile student, Examination exam) {
        if (exam.getStatus() == ExamStatus.DRAFT) {
            return false;
        }
        if (exam.getEligibilityType() == EligibilityType.ALL_ENROLLED) {
            return true;
        }
        return exam.getEligibleSectionId() != null
                && exam.getEligibleSectionId().equals(student.getSectionId());
    }

    public void verifyStudentEligibility(String studentUsername, Examination exam) {
        ownershipGuard.requireStudentEnrollment(studentUsername, exam.getSubject().getId());
        StudentProfile student = studentProfileRepository.findByUserUsernameIgnoreCase(studentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", studentUsername));
        if (!isStudentEligible(student, exam)) {
            throw new UnauthorizedAccessException("You are not eligible for this examination.");
        }
    }

    private SecurityPolicy resolvePolicy(Long policyId) {
        if (policyId != null) {
            return policyRepository.findById(policyId)
                    .orElseThrow(() -> new ResourceNotFoundException("SecurityPolicy", policyId));
        }
        return policyRepository.findFirstByInstitutionalDefaultTrue()
                .orElseGet(() -> policyRepository.save(new SecurityPolicy(
                        "Standard Institutional Proctoring",
                        3, 8, true, true, true, true, true, true, 1200L, 15, true, true
                )));
    }
}
