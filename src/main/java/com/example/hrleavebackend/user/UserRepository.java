package com.example.hrleavebackend.user;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    @EntityGraph(attributePaths = {"employee", "employee.department"})
    Optional<User> findByUsernameIgnoreCase(String username);
    @Override @EntityGraph(attributePaths = {"employee", "employee.department"})
    Optional<User> findById(Long id);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmployeeId(Long employeeId);
    boolean existsByEmployeeIdAndRoleAndActiveTrue(Long employeeId, Role role);
    @Override @EntityGraph(attributePaths = {"employee", "employee.department"})
    org.springframework.data.domain.Page<User> findAll(org.springframework.data.jpa.domain.Specification<User> spec, org.springframework.data.domain.Pageable page);
}
