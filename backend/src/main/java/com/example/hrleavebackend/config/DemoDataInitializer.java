package com.example.hrleavebackend.config;

import com.example.hrleavebackend.department.DepartmentRepository;
import com.example.hrleavebackend.employee.EmployeeRepository;
import com.example.hrleavebackend.user.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import javax.sql.DataSource;

@Component @Profile("local") @RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {
    private final DataSource dataSource;
    private final UserRepository users;
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwords;
    @Value("${app.demo.password:Demo@12345}") private String demoPassword;

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;
        if (departments.count() == 0) {
            var populator = new ResourceDatabasePopulator(new ClassPathResource("db/demo/seed.sql"));
            populator.setSqlScriptEncoding("UTF-8");
            populator.execute(dataSource);
        }
        String hash = passwords.encode(demoPassword);
        addUser("admin", Role.ADMIN, null, hash);
        addUser("manager", Role.MANAGER, "M001", hash);
        addUser("manager2", Role.MANAGER, "M002", hash);
        addUser("employee", Role.EMPLOYEE, "E001", hash);
        addUser("employee2", Role.EMPLOYEE, "E002", hash);
    }

    private void addUser(String username, Role role, String employeeCode, String hash) {
        var user = new User();
        user.setUsername(username);
        user.setRole(role);
        user.setPasswordHash(hash);
        if (employeeCode != null) {
            var employee = employees.findByEmployeeCode(employeeCode);
            if (employee.isEmpty()) return;
            user.setEmployee(employee.get());
        }
        users.save(user);
    }
}
