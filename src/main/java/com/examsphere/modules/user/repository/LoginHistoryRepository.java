package com.examsphere.modules.user.repository;

import com.examsphere.modules.user.entity.LoginHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {

    List<LoginHistory> findTop15ByUsernameIgnoreCaseOrderByOccurredAtDesc(String username);

    Page<LoginHistory> findAllByOrderByOccurredAtDesc(Pageable pageable);
}
