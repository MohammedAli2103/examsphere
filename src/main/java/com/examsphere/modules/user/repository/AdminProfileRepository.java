package com.examsphere.modules.user.repository;

import com.examsphere.modules.user.entity.AdminProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminProfileRepository extends JpaRepository<AdminProfile, Long> {

    Optional<AdminProfile> findByUserId(Long userId);

    boolean existsByAdminCodeIgnoreCase(String adminCode);
}
