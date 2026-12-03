package com.examsphere.web;

import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.modules.user.controller.AdminDashboardController;
import com.examsphere.modules.user.controller.FacultyDashboardController;
import com.examsphere.modules.user.controller.StudentDashboardController;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.UserRepository;
import com.examsphere.modules.user.service.UserService;
import com.examsphere.security.RoleBasedAuthenticationSuccessHandler;
import com.examsphere.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AdminDashboardController.class,
        FacultyDashboardController.class,
        StudentDashboardController.class
})
@Import({SecurityConfig.class, RoleBasedAuthenticationSuccessHandler.class})
class SecurityRbacWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private AuditService auditService;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private FacultyAssignmentService assignmentService;
    @MockitoBean
    private QuestionRepository questionRepository;
    @MockitoBean
    private ExaminationService examinationService;
    @MockitoBean
    private StudentEnrollmentService enrollmentService;
    @MockitoBean
    private ExamAttemptRepository attemptRepository;
    @MockitoBean
    private ExamResultRepository resultRepository;

    @Test
    void unauthenticatedUserIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "student1", roles = "STUDENT")
    void studentCannotAccessAdminOrFacultyRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "faculty1", roles = "FACULTY")
    void facultyCannotAccessAdminRoutes() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanAccessAdminDashboard() throws Exception {
        when(userRepository.countByRole(Role.STUDENT)).thenReturn(10L);
        when(userRepository.countByRole(Role.FACULTY)).thenReturn(4L);
        when(auditService.getRecentLogs()).thenReturn(List.of());

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "student1", roles = "STUDENT")
    void studentCanAccessStudentDashboard() throws Exception {
        User student = new User("student1", "s1@examsphere.edu", "Student One", "hash", Role.STUDENT);
        when(userService.getByUsername("student1")).thenReturn(student);
        when(userService.resolveInstitutionalCode(student)).thenReturn("STU-1");

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk());
    }
}
