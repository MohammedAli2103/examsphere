package com.examsphere.config;

import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Section;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.DepartmentRepository;
import com.examsphere.modules.academic.service.AcademicStructureService;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.paperbuilder.service.QuestionPaperService;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.service.QuestionBankService;
import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import com.examsphere.modules.user.repository.UserRepository;
import com.examsphere.modules.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds realistic institutional demonstration data in development mode only
 * (when examsphere.bootstrap.seed-demo-data=true and no departments exist yet).
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "examsphere.bootstrap.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AcademicStructureService academicService;
    private final FacultyAssignmentService assignmentService;
    private final StudentEnrollmentService enrollmentService;
    private final QuestionBankService questionBankService;
    private final QuestionPaperService paperService;
    private final ExaminationService examinationService;

    public DemoDataSeeder(DepartmentRepository departmentRepository,
                          UserRepository userRepository,
                          UserService userService,
                          FacultyProfileRepository facultyProfileRepository,
                          StudentProfileRepository studentProfileRepository,
                          AcademicStructureService academicService,
                          FacultyAssignmentService assignmentService,
                          StudentEnrollmentService enrollmentService,
                          QuestionBankService questionBankService,
                          QuestionPaperService paperService,
                          ExaminationService examinationService) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.facultyProfileRepository = facultyProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.academicService = academicService;
        this.assignmentService = assignmentService;
        this.enrollmentService = enrollmentService;
        this.questionBankService = questionBankService;
        this.paperService = paperService;
        this.examinationService = examinationService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (departmentRepository.count() > 0) {
            return;
        }
        Department cse = academicService.createDepartment("CSE", "Computer Science & Engineering",
                "Department of Computer Science and Software Engineering");
        Course btech = academicService.createCourse("BTECH-CSE", "B.Tech Computer Science", 8, cse.getId());
        Semester sem4 = academicService.createSemester(btech.getId(), 4, "2026-27");
        Section secA = academicService.createSection(sem4.getId(), "A");
        Subject javaOop = academicService.createSubject("CS401", "Object-Oriented Programming in Java", 4, sem4.getId(),
                "Core OOP, Concurrency, Collections, and Enterprise Java");

        User facUser = userRepository.findByUsernameIgnoreCase("faculty1")
                .orElseGet(() -> userService.createUser(new CreateUserRequest(
                        "faculty1", "faculty1@examsphere.edu", "Dr. Alan Turing", "Faculty@2026",
                        Role.FACULTY, "FAC-101", "Associate Professor", null, cse.getId(), null, null, null
                )));
        FacultyProfile facProfile = facultyProfileRepository.findByUserId(facUser.getId()).orElseThrow();
        academicService.updateFacultyDepartment(facProfile.getId(), cse.getId(), "Associate Professor");

        User stu1User = userRepository.findByUsernameIgnoreCase("student1")
                .orElseGet(() -> userService.createUser(new CreateUserRequest(
                        "student1", "student1@examsphere.edu", "Ada Lovelace", "Student@2026",
                        Role.STUDENT, "2026CSE001", null, 2026, cse.getId(), btech.getId(), sem4.getId(), secA.getId()
                )));
        StudentProfile stu1 = studentProfileRepository.findByUserId(stu1User.getId()).orElseThrow();
        academicService.updateStudentAcademicPlacement(stu1.getId(), secA.getId());

        User stu2User = userRepository.findByUsernameIgnoreCase("student2")
                .orElseGet(() -> userService.createUser(new CreateUserRequest(
                        "student2", "student2@examsphere.edu", "Grace Hopper", "Student@2026",
                        Role.STUDENT, "2026CSE002", null, 2026, cse.getId(), btech.getId(), sem4.getId(), secA.getId()
                )));
        StudentProfile stu2 = studentProfileRepository.findByUserId(stu2User.getId()).orElseThrow();
        academicService.updateStudentAcademicPlacement(stu2.getId(), secA.getId());

        assignmentService.assignFaculty(facProfile.getId(), javaOop.getId(), secA.getId());
        enrollmentService.enrollSectionInSubject(secA.getId(), javaOop.getId());

        McqQuestion q1 = questionBankService.createMcqQuestion(
                "faculty1", javaOop.getId(), DifficultyLevel.EASY, "Polymorphism",
                "Which Java mechanism enables runtime method dispatch on overridden methods?",
                new BigDecimal("5.00"), false, new BigDecimal("1.00"), false,
                List.of(
                        new McqQuestion.OptionDraft("Dynamic method dispatch via virtual method table", true),
                        new McqQuestion.OptionDraft("Static method overloading at compile time", false),
                        new McqQuestion.OptionDraft("Preprocessor macro expansion", false),
                        new McqQuestion.OptionDraft("Manual pointer casting", false)
                ), null
        );
        McqQuestion q2 = questionBankService.createMcqQuestion(
                "faculty1", javaOop.getId(), DifficultyLevel.MEDIUM, "Concurrency",
                "Select all thread-safe constructs in the java.util.concurrent package.",
                new BigDecimal("5.00"), true, BigDecimal.ZERO, true,
                List.of(
                        new McqQuestion.OptionDraft("ConcurrentHashMap", true),
                        new McqQuestion.OptionDraft("ReentrantLock", true),
                        new McqQuestion.OptionDraft("ArrayList", false),
                        new McqQuestion.OptionDraft("HashMap", false)
                ), null
        );
        DescriptiveQuestion q3 = questionBankService.createDescriptiveQuestion(
                "faculty1", javaOop.getId(), DifficultyLevel.HARD, "OOP & Architecture",
                "Explain how interfaces and abstract classes complement each other in a layered Spring Boot application.",
                new BigDecimal("10.00"),
                "4 marks for abstract class shared state/template, 4 marks for interface contracts/polymorphism, 2 marks for concrete example.",
                250, null
        );

        QuestionPaper paper = paperService.createDraftPaper("faculty1", javaOop.getId(),
                "CS401 Demo Midterm Paper", "Answer all questions carefully.");
        paperService.addQuestionToPaper("faculty1", paper.getId(), q1.getId(), new BigDecimal("5.00"));
        paperService.addQuestionToPaper("faculty1", paper.getId(), q2.getId(), new BigDecimal("5.00"));
        paperService.addQuestionToPaper("faculty1", paper.getId(), q3.getId(), new BigDecimal("10.00"));
        paperService.finalizePaper("faculty1", paper.getId());

        Examination exam = examinationService.createExamination(
                "faculty1",
                "CS401 Java OOP Midterm",
                paper.getId(),
                null,
                LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusHours(4),
                45,
                new BigDecimal("8.00"),
                true,
                false,
                "Keep fullscreen active. Answers are autosaved automatically.",
                EligibilityType.ALL_ENROLLED,
                null
        );
        examinationService.publishExamination("faculty1", exam.getId());

        log.info("Demo data seeded: faculty1 / Faculty@2026, student1 / Student@2026, student2 / Student@2026");
    }
}
