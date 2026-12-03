package com.examsphere.unit;

import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.common.TestEntitySupport;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.report.service.AnalyticsService;
import com.examsphere.modules.report.service.ReportExportService;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ReportExportServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private ExaminationRepository examinationRepository;
    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private ExamResultRepository resultRepository;
    @Mock private SecurityEventRepository securityEventRepository;

    private ExamResult sampleResult(String subjectCode, String rollNumber, String obtained) {
        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject(subjectCode, "Java OOP", 4, sem, "");
        FacultyProfile fac = new FacultyProfile(new User("prof", "p@e.edu", "Prof", "h", Role.FACULTY), "F1", "Prof", null);
        DescriptiveQuestion q = new DescriptiveQuestion(sub, fac, DifficultyLevel.EASY, "T", "P", new BigDecimal("50"), "R", 100);
        TestEntitySupport.setId(q, 1L);
        QuestionPaper paper = new QuestionPaper("P1", sub, fac, "");
        paper.addQuestion(q, new BigDecimal("50"));
        paper.finalizePaper();
        SecurityPolicy pol = new SecurityPolicy("Def", 3, 8, true, true, true, true, true, true, 1200L, 15, true, true);
        Examination exam = new Examination("Midterm", sub, paper, fac, pol,
                Instant.now().minus(10, ChronoUnit.MINUTES), Instant.now().plus(50, ChronoUnit.MINUTES),
                60, new BigDecimal("20"), true, false, "", EligibilityType.ALL_ENROLLED, null);
        StudentProfile student = new StudentProfile(new User("s1", "s1@e.edu", "Ada Lovelace", "h", Role.STUDENT), rollNumber, 2026);
        ExamAttempt attempt = new ExamAttempt(exam, student, Instant.now(), Instant.now().plus(60, ChronoUnit.MINUTES), "1.1.1.1", "sess", "1");

        ExamResult result = new ExamResult(attempt);
        result.updateScores(new BigDecimal(obtained), new BigDecimal("50"), new BigDecimal("20"), false);
        result.publish(Instant.now());
        return result;
    }

    @Test
    void generatesValidPdfAndCsvExports() {
        ReportExportService exportService = new ReportExportService();
        ExamResult result = sampleResult("CS401", "2026CSE001", "44");
        Examination exam = result.getAttempt().getExamination();

        byte[] studentPdf = exportService.generateStudentResultPdf(result);
        assertThat(new String(studentPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        byte[] examPdf = exportService.generateExamPerformancePdf(exam, List.of(result));
        assertThat(new String(examPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        byte[] csv = exportService.generateExamPerformanceCsv(exam, List.of(result));
        String csvText = new String(csv, StandardCharsets.UTF_8);
        assertThat(csvText).contains("ExamTitle,SubjectCode,RollNumber,StudentName");
        assertThat(csvText).contains("2026CSE001");
        assertThat(csvText).contains("44.00");
        assertThat(csvText).contains("PASSED");
    }

    @Test
    void summarizesStudentStrengthsAndFocusAreasViaStreams() {
        AnalyticsService analyticsService = new AnalyticsService(
                userRepository, subjectRepository, examinationRepository,
                attemptRepository, resultRepository, securityEventRepository);

        ExamResult strong = sampleResult("CS401", "2026CSE001", "45"); // 90%
        ExamResult weak = sampleResult("CS402", "2026CSE001", "18");   // 36%

        var summary = analyticsService.summarizeStudentResults(List.of(strong, weak));
        assertThat(summary.strengths()).hasSize(1);
        assertThat(summary.strengths().get(0)).contains("CS401");
        assertThat(summary.needsAttention()).hasSize(1);
        assertThat(summary.needsAttention().get(0)).contains("CS402");
    }
}
