package com.examsphere.modules.user.repository;

import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.AccountStatus;
import com.examsphere.modules.user.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    List<User> findByRoleOrderByFullNameAsc(Role role);

    Page<User> findByRole(Role role, Pageable pageable);

    long countByRole(Role role);

    long countByStatus(AccountStatus status);
}
