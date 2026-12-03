package com.examsphere.integration;

import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.repository.DepartmentRepository;
import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full Spring Boot + PostgreSQL integration verification via Testcontainers.
 * Automatically disabled when Docker daemon is unavailable on the host machine.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class PostgresIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("examsphere_test")
            .withUsername("testuser")
            .withPassword("testpass");

    @DynamicPropertySource
    static void registerPgProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserService userService;

    @Test
    void persistsEntitiesAndEnforcesJpaConstraintsOnPostgreSQL() {
        Department dept = departmentRepository.save(new Department("ECE", "Electronics", "ECE Dept"));
        assertThat(dept.getId()).isNotNull();

        var created = userService.createUser(new CreateUserRequest(
                "pgstudent", "pg@examsphere.edu", "PG Student", "StrongPass!1",
                Role.STUDENT, "PG-001", null, 2026, dept.getId(), null, null, null
        ));
        assertThat(created.getId()).isNotNull();
        assertThat(userService.getByUsername("pgstudent").getEmail()).isEqualTo("pg@examsphere.edu");
    }
}
