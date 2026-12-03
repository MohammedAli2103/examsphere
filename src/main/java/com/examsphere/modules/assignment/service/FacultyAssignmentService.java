package com.examsphere.modules.assignment.service;

import com.examsphere.common.exception.DuplicateResourceException;
import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Section;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.SectionRepository;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.assignment.entity.FacultyAssignment;
import com.examsphere.modules.assignment.repository.FacultyAssignmentRepository;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FacultyAssignmentService {

    private final FacultyAssignmentRepository assignmentRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final SubjectRepository subjectRepository;
    private final SectionRepository sectionRepository;
    private final AuditService auditService;

    public FacultyAssignmentService(FacultyAssignmentRepository assignmentRepository,
                                    FacultyProfileRepository facultyProfileRepository,
                                    SubjectRepository subjectRepository,
                                    SectionRepository sectionRepository,
                                    AuditService auditService) {
        this.assignmentRepository = assignmentRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.subjectRepository = subjectRepository;
        this.sectionRepository = sectionRepository;
        this.auditService = auditService;
    }

    @Transactional
    public FacultyAssignment assignFaculty(Long facultyId, Long subjectId, Long sectionId) {
        FacultyProfile faculty = facultyProfileRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyProfile", facultyId));
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section", sectionId));

        if (!subject.getSemester().getId().equals(section.getSemester().getId())) {
            throw new ValidationException("Section must belong to the same semester as the selected subject.");
        }
        if (assignmentRepository.existsByFacultyIdAndSubjectIdAndSectionId(facultyId, subjectId, sectionId)) {
            throw new DuplicateResourceException("Faculty is already assigned to this subject and section.");
        }

        FacultyAssignment saved = assignmentRepository.save(new FacultyAssignment(faculty, subject, section));
        auditService.log("FACULTY_ASSIGNED", "FacultyAssignment", String.valueOf(saved.getId()),
                "Assigned " + faculty.getEmployeeCode() + " to " + subject.getCode() + " (" + section.getName() + ")");
        return saved;
    }

    @Transactional
    public void toggleAssignment(Long assignmentId) {
        FacultyAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyAssignment", assignmentId));
        assignment.setActive(!assignment.isActive());
    }

    @Transactional(readOnly = true)
    public List<FacultyAssignment> listAllAssignments() {
        return assignmentRepository.findAllByOrderByAssignedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<FacultyAssignment> listAssignmentsForFaculty(String username) {
        return assignmentRepository.findByFacultyUserUsernameIgnoreCaseAndActiveTrue(username);
    }

    @Transactional(readOnly = true)
    public List<Subject> getAssignedSubjectsForFaculty(String username) {
        return listAssignmentsForFaculty(username).stream()
                .map(FacultyAssignment::getSubject)
                .distinct()
                .toList();
    }
}
