package com.examsphere.unit;

import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.common.TestEntitySupport;
import com.examsphere.modules.enrollment.repository.StudentEnrollmentRepository;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.enums.ExamStatus;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.questionbank.service.QuestionBankService;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.security.OwnershipGuardService;
import com.examsphere.common.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestionBankAndExamTest {

    @Mock private QuestionRepository questionRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private FacultyProfileRepository facultyProfileRepository;
    @Mock private FacultyAssignmentService assignmentService;
    @Mock private OwnershipGuardService ownershipGuard;
    @Mock private FileStorageService fileStorageService;
    @Mock private AuditService auditService;

    private Subject sampleSubject() {
        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject("CS401", "Java OOP", 4, sem, "");
        TestEntitySupport.setId(sub, 10L);
        return sub;
    }

    private FacultyProfile sampleFaculty() {
        return new FacultyProfile(new User("prof", "prof@e.edu", "Prof", "h", Role.FACULTY), "FAC-1", "Prof", null);
    }

    @Test
    void singleChoiceMcqRejectsMultipleCorrectOptions() {
        McqQuestion mcq = new McqQuestion(sampleSubject(), sampleFaculty(), DifficultyLevel.EASY,
                "OOP", "What is polymorphism?", new BigDecimal("2"), false, BigDecimal.ZERO, false);
        mcq.replaceOptions(List.of(
                new McqQuestion.OptionDraft("A", true),
                new McqQuestion.OptionDraft("B", true)
        ));

        assertThatThrownBy(mcq::validateStructure).isInstanceOf(ValidationException.class);
    }

    @Test
    void descriptiveQuestionRequiresRubric() {
        DescriptiveQuestion desc = new DescriptiveQuestion(sampleSubject(), sampleFaculty(),
                DifficultyLevel.MEDIUM, "Threads", "Explain ReentrantLock",
                new BigDecimal("10"), "   ", 300);

        assertThatThrownBy(desc::validateStructure).isInstanceOf(ValidationException.class);
    }

    @Test
    void csvBulkQuestionImportCreatesValidRowsAndReportsInvalidRows() {
        Subject subject = sampleSubject();
        FacultyProfile faculty = sampleFaculty();
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(subject));
        when(facultyProfileRepository.findByUserUsernameIgnoreCase("prof")).thenReturn(Optional.of(faculty));
        when(questionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String csv = """
                type,difficulty,topic,promptText,maxMarks,negativeMarks,optionsOrRubric,correctIndices
                MCQ_SINGLE,EASY,Inheritance,Which keyword extends a class?,2,0.5,extends|implements|super,1
                DESCRIPTIVE,HARD,Concurrency,Explain happens-before,10,0,Mention volatile and lock ordering,250
                MCQ_SINGLE,EASY,BadRow
                """;
        MockMultipartFile file = new MockMultipartFile("file", "questions.csv", "text/csv",
                csv.getBytes(StandardCharsets.UTF_8));

        QuestionBankService service = new QuestionBankService(
                questionRepository, subjectRepository, facultyProfileRepository,
                assignmentService, ownershipGuard, fileStorageService, auditService);

        QuestionBankService.QuestionImportReport report = service.importFromCsv("prof", 10L, file);
        assertThat(report.importedCount()).isEqualTo(2);
        assertThat(report.skippedCount()).isEqualTo(1);
    }

    @Test
    void questionPaperCalculatesMarksAndExaminationEnforcesValidityAndPublish() {
        Subject subject = sampleSubject();
        FacultyProfile faculty = sampleFaculty();

        McqQuestion q1 = new McqQuestion(subject, faculty, DifficultyLevel.EASY, "OOP", "Q1",
                new BigDecimal("5"), false, BigDecimal.ZERO, false);
        TestEntitySupport.setId(q1, 1L);
        DescriptiveQuestion q2 = new DescriptiveQuestion(subject, faculty, DifficultyLevel.HARD, "OOP", "Q2",
                new BigDecimal("15"), "Rubric", 200);
        TestEntitySupport.setId(q2, 2L);

        QuestionPaper paper = new QuestionPaper("Midterm Set A", subject, faculty, "Attempt all");
        paper.addQuestion(q1, new BigDecimal("5"));
        paper.addQuestion(q2, new BigDecimal("15"));
        paper.finalizePaper();

        assertThat(paper.getTotalMarks()).isEqualByComparingTo("20");
        assertThat(paper.isFinalized()).isTrue();

        SecurityPolicy policy = new SecurityPolicy("Default", 3, 8, true, true, true, true, true, true, 1200L, 15, true, true);
        Instant start = Instant.now().minus(5, ChronoUnit.MINUTES);
        Instant end = Instant.now().plus(60, ChronoUnit.MINUTES);

        Examination exam = new Examination("Midterm", subject, paper, faculty, policy,
                start, end, 45, new BigDecimal("8"), true, false, "Instructions",
                EligibilityType.SECTION_ONLY, 55L);
        exam.publish();

        assertThat(exam.getStatus()).isEqualTo(ExamStatus.PUBLISHED);
        assertThat(exam.isWindowOpenAt(Instant.now())).isTrue();

        StudentProfile eligible = new StudentProfile(
                new User("s1", "s1@e.edu", "S1", "h", Role.STUDENT), "STU-1", 2026);
        eligible.setSectionId(55L);
        StudentProfile ineligible = new StudentProfile(
                new User("s2", "s2@e.edu", "S2", "h", Role.STUDENT), "STU-2", 2026);
        ineligible.setSectionId(99L);

        assertThat(exam.getEligibleSectionId()).isEqualTo(eligible.getSectionId());
        assertThat(exam.getEligibleSectionId()).isNotEqualTo(ineligible.getSectionId());
    }
}
