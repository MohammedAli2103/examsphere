package com.examsphere.web;

import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.common.TestEntitySupport;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.report.service.AnalyticsService;
import com.examsphere.modules.result.controller.StudentResultController;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.security.RoleBasedAuthenticationSuccessHandler;
import com.examsphere.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StudentResultController.class)
@Import({SecurityConfig.class, RoleBasedAuthenticationSuccessHandler.class})
class SecurityNegativeWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExamResultRepository resultRepository;
    @MockitoBean
    private AnalyticsService analyticsService;

    private ExamResult buildResultForStudent(String ownerUsername, boolean published) {
        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject("CS401", "Java", 4, sem, "");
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
        StudentProfile student = new StudentProfile(new User(ownerUsername, ownerUsername + "@e.edu", "Student", "h", Role.STUDENT), "STU-1", 2026);
        ExamAttempt attempt = new ExamAttempt(exam, student, Instant.now(), Instant.now().plus(60, ChronoUnit.MINUTES), "1.1.1.1", "sess", "1");

        ExamResult result = new ExamResult(attempt);
        result.updateScores(new BigDecimal("40"), new BigDecimal("50"), new BigDecimal("20"), false);
        if (published) {
            result.publish(Instant.now());
        }
        return result;
    }

    @Test
    @WithMockUser(username = "student1", roles = "STUDENT")
    void studentCannotViewUnpublishedResult() throws Exception {
        ExamResult unpublished = buildResultForStudent("student1", false);
        when(resultRepository.findById(10L)).thenReturn(Optional.of(unpublished));

        mockMvc.perform(get("/student/results/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student2", roles = "STUDENT")
    void studentCannotViewAnotherStudentsPublishedResult() throws Exception {
        ExamResult otherStudentResult = buildResultForStudent("student1", true);
        when(resultRepository.findById(11L)).thenReturn(Optional.of(otherStudentResult));

        mockMvc.perform(get("/student/results/11"))
                .andExpect(status().isForbidden());
    }
}
