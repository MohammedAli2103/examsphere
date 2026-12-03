package com.examsphere.unit;

import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Section;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.CourseRepository;
import com.examsphere.modules.academic.repository.DepartmentRepository;
import com.examsphere.modules.academic.repository.SectionRepository;
import com.examsphere.modules.academic.repository.SemesterRepository;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.academic.service.AcademicStructureService;
import com.examsphere.modules.assignment.repository.FacultyAssignmentRepository;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.enrollment.enums.EnrollmentStatus;
import com.examsphere.modules.enrollment.repository.StudentEnrollmentRepository;
import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import com.examsphere.security.OwnershipGuardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcademicAndEnrollmentTest {

    @Mock private DepartmentRepository departmentRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private SemesterRepository semesterRepository;
    @Mock private SectionRepository sectionRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private FacultyProfileRepository facultyProfileRepository;
    @Mock private FacultyAssignmentRepository facultyAssignmentRepository;
    @Mock private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock private AuditService auditService;

    @Test
    void preventsDuplicateDepartmentCreation() {
        AcademicStructureService service = new AcademicStructureService(
                departmentRepository, courseRepository, semesterRepository, sectionRepository,
                subjectRepository, studentProfileRepository, facultyProfileRepository, auditService);
        when(departmentRepository.existsByCodeIgnoreCase("CSE")).thenReturn(true);

        assertThatThrownBy(() -> service.createDepartment("CSE", "Computer Science", ""))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void preventsDuplicateStudentEnrollment() {
        StudentEnrollmentService service = new StudentEnrollmentService(
                studentEnrollmentRepository, studentProfileRepository, subjectRepository, auditService);
        when(studentEnrollmentRepository.existsByStudentIdAndSubjectId(1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.enrollStudent(1L, 10L))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void facultyAssignmentRejectsMismatchedSemesterBetweenSubjectAndSection() {
        FacultyAssignmentService service = new FacultyAssignmentService(
                facultyAssignmentRepository, facultyProfileRepository, subjectRepository, sectionRepository, auditService);

        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem1 = new Semester(course, 1, "2026-27");
        Semester sem2 = new Semester(course, 2, "2026-27");
        // Set distinct IDs via reflection for pure unit test
        setId(sem1, 100L);
        setId(sem2, 200L);

        Subject subject = new Subject("CS101", "Intro", 4, sem1, "");
        Section section = new Section(sem2, "A");
        FacultyProfile faculty = new FacultyProfile(
                new User("prof", "prof@e.edu", "Prof", "h", Role.FACULTY), "FAC-1", "Prof", null);

        when(facultyProfileRepository.findById(1L)).thenReturn(Optional.of(faculty));
        when(subjectRepository.findById(2L)).thenReturn(Optional.of(subject));
        when(sectionRepository.findById(3L)).thenReturn(Optional.of(section));

        assertThatThrownBy(() -> service.assignFaculty(1L, 2L, 3L))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void ownershipGuardBlocksUnassignedFacultyAndUnenrolledStudent() {
        OwnershipGuardService guard = new OwnershipGuardService(
                facultyAssignmentRepository, studentEnrollmentRepository);
        when(facultyAssignmentRepository.existsByFacultyUserUsernameIgnoreCaseAndSubjectIdAndActiveTrue("prof1", 99L))
                .thenReturn(false);
        when(studentEnrollmentRepository.existsByStudentUserUsernameIgnoreCaseAndSubjectIdAndStatus(
                "stud1", 99L, EnrollmentStatus.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> guard.requireFacultySubjectAccess("prof1", 99L))
                .isInstanceOf(UnauthorizedAccessException.class);
        assertThatThrownBy(() -> guard.requireStudentEnrollment("stud1", 99L))
                .isInstanceOf(UnauthorizedAccessException.class);
    }

    private void setId(Object entity, Long id) {
        try {
            var field = entity.getClass().getSuperclass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
