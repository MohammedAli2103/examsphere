package com.examsphere.modules.user.repository;

import com.examsphere.modules.user.entity.FacultyProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacultyProfileRepository extends JpaRepository<FacultyProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<FacultyProfile> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    Optional<FacultyProfile> findByUserUsernameIgnoreCase(String username);

    @EntityGraph(attributePaths = {"user"})
    List<FacultyProfile> findAllByOrderByEmployeeCodeAsc();

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);
}
