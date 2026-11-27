package com.example.hrleavebackend.leave;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Optional;
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long>, JpaSpecificationExecutor<LeaveRequest> {
    @Query("select (count(l) > 0) from LeaveRequest l where l.employee.id = :employeeId " +
        "and l.status in (com.example.hrleavebackend.leave.LeaveStatus.PENDING, com.example.hrleavebackend.leave.LeaveStatus.APPROVED) " +
        "and l.fromDate <= :toDate and l.toDate >= :fromDate")
    boolean overlaps(@Param("employeeId") Long employeeId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeaveRequest l where l.id = :id")
    Optional<LeaveRequest> findLockedById(@Param("id") Long id);
    @Override @EntityGraph(attributePaths = {"employee", "employee.department", "employee.manager", "approver"})
    org.springframework.data.domain.Page<LeaveRequest> findAll(org.springframework.data.jpa.domain.Specification<LeaveRequest> spec, org.springframework.data.domain.Pageable page);
}
