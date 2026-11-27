package com.example.hrleavebackend.department;

import com.example.hrleavebackend.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "departments") @Getter @Setter @NoArgsConstructor
public class Department extends BaseEntity {
    @Column(nullable = false, length = 30) private String code;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false) private boolean active = true;
}
