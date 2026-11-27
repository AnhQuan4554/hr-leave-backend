package com.example.hrleavebackend.employee;

import com.example.hrleavebackend.common.BaseEntity;
import com.example.hrleavebackend.department.Department;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "employees") @Getter @Setter @NoArgsConstructor
public class Employee extends BaseEntity {
    @Column(nullable = false, length = 30) private String employeeCode;
    @Column(nullable = false, length = 150) private String fullName;
    @Column(nullable = false, length = 254) private String email;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "department_id") private Department department;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "manager_id") private Employee manager;
    @Column(nullable = false) private boolean active = true;
}
