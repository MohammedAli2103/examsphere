package com.examsphere.modules.academic.repository;

import com.examsphere.modules.academic.entity.Subject;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    boolean existsByCodeIgnoreCase(String code);

    Optional<Subject> findByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = {"semester", "semester.course"})
    List<Subject> findAllByOrderByCodeAsc();

    List<Subject> findBySemesterIdOrderByCodeAsc(Long semesterId);
}
