package com.example.hrleavebackend.employee;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findLockedById(@Param("id") Long id);
    boolean existsByManagerId(Long managerId);
    Optional<Employee> findByEmployeeCode(String employeeCode);
    @Override @EntityGraph(attributePaths = {"department", "manager"})
    org.springframework.data.domain.Page<Employee> findAll(org.springframework.data.jpa.domain.Specification<Employee> spec, org.springframework.data.domain.Pageable page);
}
