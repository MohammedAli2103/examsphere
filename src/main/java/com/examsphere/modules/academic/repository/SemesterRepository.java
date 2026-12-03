package com.examsphere.modules.academic.repository;

import com.examsphere.modules.academic.entity.Semester;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SemesterRepository extends JpaRepository<Semester, Long> {

    boolean existsByCourseIdAndSemesterNumberAndAcademicYearIgnoreCase(Long courseId, int semesterNumber, String academicYear);

    @EntityGraph(attributePaths = {"course", "course.department"})
    List<Semester> findAllByOrderByAcademicYearDescSemesterNumberAsc();
}
