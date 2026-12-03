package com.examsphere.modules.examsecurity.repository;

import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SecurityPolicyRepository extends JpaRepository<SecurityPolicy, Long> {

    Optional<SecurityPolicy> findFirstByInstitutionalDefaultTrue();

    boolean existsByPolicyNameIgnoreCase(String policyName);

    List<SecurityPolicy> findAllByOrderByPolicyNameAsc();
}
