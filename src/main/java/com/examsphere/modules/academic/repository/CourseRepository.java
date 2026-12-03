package com.examsphere.modules.academic.repository;

import com.examsphere.modules.academic.entity.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {

    boolean existsByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = {"department"})
    List<Course> findAllByOrderByCodeAsc();

    List<Course> findByDepartmentIdOrderByNameAsc(Long departmentId);
}
