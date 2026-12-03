package com.examsphere.modules.academic.repository;

import com.examsphere.modules.academic.entity.Section;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SectionRepository extends JpaRepository<Section, Long> {

    boolean existsBySemesterIdAndNameIgnoreCase(Long semesterId, String name);

    @EntityGraph(attributePaths = {"semester", "semester.course"})
    List<Section> findAllByOrderByNameAsc();

    List<Section> findBySemesterIdOrderByNameAsc(Long semesterId);
}
