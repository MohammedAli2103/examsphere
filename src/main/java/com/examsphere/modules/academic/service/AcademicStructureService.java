package com.examsphere.modules.academic.service;

import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.common.exception.ResourceNotFoundException;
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
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AcademicStructureService {

    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final AuditService auditService;

    public AcademicStructureService(DepartmentRepository departmentRepository,
                                    CourseRepository courseRepository,
                                    SemesterRepository semesterRepository,
                                    SectionRepository sectionRepository,
                                    SubjectRepository subjectRepository,
                                    StudentProfileRepository studentProfileRepository,
                                    FacultyProfileRepository facultyProfileRepository,
                                    AuditService auditService) {
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.subjectRepository = subjectRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Department createDepartment(String code, String name, String description) {
        if (departmentRepository.existsByCodeIgnoreCase(code.trim())
                || departmentRepository.existsByNameIgnoreCase(name.trim())) {
            throw new DuplicateResourceException("Department code or name already exists.");
        }
        Department dept = departmentRepository.save(new Department(code, name, description));
        auditService.log("DEPARTMENT_CREATED", "Department", String.valueOf(dept.getId()),
                "Created department " + dept.getCode() + " - " + dept.getName());
        return dept;
    }

    @Transactional
    public Course createCourse(String code, String name, int durationSemesters, Long departmentId) {
        if (durationSemesters < 1 || durationSemesters > 12) {
            throw new ValidationException("Course duration must be between 1 and 12 semesters.");
        }
        if (courseRepository.existsByCodeIgnoreCase(code.trim())) {
            throw new DuplicateResourceException("Course code already exists: " + code);
        }
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
        Course course = courseRepository.save(new Course(code, name, durationSemesters, department));
        auditService.log("COURSE_CREATED", "Course", String.valueOf(course.getId()),
                "Created course " + course.getCode());
        return course;
    }

    @Transactional
    public Semester createSemester(Long courseId, int semesterNumber, String academicYear) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course", courseId));
        if (semesterNumber < 1 || semesterNumber > course.getDurationSemesters()) {
            throw new ValidationException("Semester number must be between 1 and " + course.getDurationSemesters());
        }
        if (semesterRepository.existsByCourseIdAndSemesterNumberAndAcademicYearIgnoreCase(
                courseId, semesterNumber, academicYear.trim())) {
            throw new DuplicateResourceException("Semester already exists for course and academic year.");
        }
        Semester semester = semesterRepository.save(new Semester(course, semesterNumber, academicYear));
        auditService.log("SEMESTER_CREATED", "Semester", String.valueOf(semester.getId()),
                "Created " + semester.getDisplayLabel());
        return semester;
    }

    @Transactional
    public Section createSection(Long semesterId, String name) {
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester", semesterId));
        if (sectionRepository.existsBySemesterIdAndNameIgnoreCase(semesterId, name.trim())) {
            throw new DuplicateResourceException("Section already exists in this semester.");
        }
        Section section = sectionRepository.save(new Section(semester, name));
        auditService.log("SECTION_CREATED", "Section", String.valueOf(section.getId()),
                "Created section " + section.getName() + " for " + semester.getDisplayLabel());
        return section;
    }

    @Transactional
    public Subject createSubject(String code, String name, int credits, Long semesterId, String description) {
        if (credits < 1 || credits > 10) {
            throw new ValidationException("Subject credits must be between 1 and 10.");
        }
        if (subjectRepository.existsByCodeIgnoreCase(code.trim())) {
            throw new DuplicateResourceException("Subject code already exists: " + code);
        }
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester", semesterId));
        Subject subject = subjectRepository.save(new Subject(code, name, credits, semester, description));
        auditService.log("SUBJECT_CREATED", "Subject", String.valueOf(subject.getId()),
                "Created subject " + subject.getCode() + " - " + subject.getName());
        return subject;
    }

    @Transactional
    public void updateStudentAcademicPlacement(Long studentProfileId, Long sectionId) {
        StudentProfile student = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", studentProfileId));
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section", sectionId));
        Semester semester = section.getSemester();
        Course course = semester.getCourse();
        student.setSectionId(section.getId());
        student.setSemesterId(semester.getId());
        student.setCourseId(course.getId());
        student.setDepartmentId(course.getDepartment().getId());
    }

    @Transactional
    public void updateFacultyDepartment(Long facultyProfileId, Long departmentId, String designation) {
        FacultyProfile faculty = facultyProfileRepository.findById(facultyProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyProfile", facultyProfileId));
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
        faculty.setDepartmentId(department.getId());
        if (designation != null && !designation.isBlank()) {
            faculty.setDesignation(designation.trim());
        }
    }

    @Transactional(readOnly = true)
    public List<Department> listDepartments() {
        return departmentRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Course> listCourses() {
        return courseRepository.findAllByOrderByCodeAsc();
    }

    @Transactional(readOnly = true)
    public List<Semester> listSemesters() {
        return semesterRepository.findAllByOrderByAcademicYearDescSemesterNumberAsc();
    }

    @Transactional(readOnly = true)
    public List<Section> listSections() {
        return sectionRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Subject> listSubjects() {
        return subjectRepository.findAllByOrderByCodeAsc();
    }
}
