package com.examsphere.modules.user.repository;

import com.examsphere.modules.user.entity.StudentProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<StudentProfile> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    Optional<StudentProfile> findByUserUsernameIgnoreCase(String username);

    @EntityGraph(attributePaths = {"user"})
    List<StudentProfile> findAllByOrderByRollNumberAsc();

    @EntityGraph(attributePaths = {"user"})
    List<StudentProfile> findBySectionIdOrderByRollNumberAsc(Long sectionId);

    boolean existsByRollNumberIgnoreCase(String rollNumber);
}
