package com.example.hrleavebackend.leave;

import com.example.hrleavebackend.common.BaseEntity;
import com.example.hrleavebackend.employee.Employee;
import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity @Table(name = "leave_requests") @Getter @Setter @NoArgsConstructor
public class LeaveRequest extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "employee_id") private Employee employee;
    @Column(nullable = false) private LocalDate fromDate;
    @Column(nullable = false) private LocalDate toDate;
    @Column(nullable = false, length = 1000) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private LeaveStatus status = LeaveStatus.PENDING;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "approver_id") private Employee approver;
    private Instant approvedAt;
    @Column(length = 1000) private String rejectionReason;
}
