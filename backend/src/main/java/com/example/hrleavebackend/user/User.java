package com.example.hrleavebackend.user;

import com.example.hrleavebackend.common.BaseEntity;
import com.example.hrleavebackend.employee.Employee;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "users") @Getter @Setter @NoArgsConstructor
public class User extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "employee_id") private Employee employee;
    @Column(nullable = false, length = 60) private String username;
    @Column(nullable = false, length = 100) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Role role;
    @Column(nullable = false) private boolean active = true;
}
