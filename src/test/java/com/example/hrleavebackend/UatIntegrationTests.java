package com.example.hrleavebackend;

import com.example.hrleavebackend.employee.EmployeeRepository;
import com.example.hrleavebackend.leave.*;
import com.example.hrleavebackend.user.UserRepository;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL:jdbc:mariadb://127.0.0.1:3307/hr_leave_test}")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class UatIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EmployeeRepository employees;
    @Autowired LeaveRequestRepository leaves;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void verifyTestDatabase() { assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class)).endsWith("_test"); }

    String token(String username) throws Exception {
        return body(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("username", username, "password", "Demo@12345")))).andExpect(status().isOk()).andReturn())
            .get("accessToken").asText();
    }
    JsonNode body(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsString()); }
    String leaveBody(String from, String to) throws Exception {
        return json.writeValueAsString(Map.of("fromDate", from, "toDate", to, "reason", "Việc gia đình"));
    }
    long createLeave(String employee, String from, String to) throws Exception {
        return body(mvc.perform(post("/api/leave-requests").header("Authorization", "Bearer " + token(employee))
            .contentType(MediaType.APPLICATION_JSON).content(leaveBody(from, to))).andExpect(status().isCreated()).andReturn()).get("id").asLong();
    }

    @Test void tc01_employeeCannotCreateEmployee() throws Exception {
        mvc.perform(post("/api/employees").header("Authorization", "Bearer " + token("employee"))
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"employeeCode":"X1","fullName":"Test","email":"test@example.test","departmentId":1,"active":true}
                """)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
    @Test void tc02_reversedDateRangeRejected() throws Exception {
        mvc.perform(post("/api/leave-requests").header("Authorization", "Bearer " + token("employee"))
            .contentType(MediaType.APPLICATION_JSON).content(leaveBody("2030-01-05", "2030-01-01")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_DATE_RANGE"));
    }
    @Test void tc03_pendingOverlapRejectedIncludingBoundaries() throws Exception {
        createLeave("employee", "2030-02-01", "2030-02-05");
        mvc.perform(post("/api/leave-requests").header("Authorization", "Bearer " + token("employee"))
            .contentType(MediaType.APPLICATION_JSON).content(leaveBody("2030-02-05", "2030-02-06")))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LEAVE_DATE_OVERLAP"));
    }
    @Test void tc04_managerCanOnlyApproveDirectReports() throws Exception {
        long id = createLeave("employee2", "2030-03-01", "2030-03-02");
        mvc.perform(patch("/api/leave-requests/{id}/approve", id).header("Authorization", "Bearer " + token("manager")))
            .andExpect(status().isForbidden());
        mvc.perform(patch("/api/leave-requests/{id}/approve", id).header("Authorization", "Bearer " + token("manager2")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
    }
    @Test void sameDepartmentDoesNotGrantApprovalWithoutAssignment() throws Exception {
        var employee = employees.findByEmployeeCode("E001").orElseThrow();
        employee.setManager(null);
        employees.saveAndFlush(employee);
        long id = createLeave("employee", "2030-09-01", "2030-09-02");
        String manager = token("manager");
        mvc.perform(get("/api/leave-requests").header("Authorization", "Bearer " + manager))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].canApprove").value(false));
        mvc.perform(patch("/api/leave-requests/{id}/approve", id).header("Authorization", "Bearer " + manager))
            .andExpect(status().isForbidden());
    }
    @Test void unsupportedMethodReturnsStandard405Error() throws Exception {
        mvc.perform(delete("/api/departments/1").header("Authorization", "Bearer " + token("admin")))
            .andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }
    @Test void tc05_approvedRequestCannotBeApprovedAgain() throws Exception {
        long id = createLeave("employee", "2030-04-01", "2030-04-01");
        String manager = token("manager");
        mvc.perform(patch("/api/leave-requests/{id}/approve", id).header("Authorization", "Bearer " + manager)).andExpect(status().isOk());
        mvc.perform(patch("/api/leave-requests/{id}/approve", id).header("Authorization", "Bearer " + manager))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LEAVE_ALREADY_PROCESSED"));
    }
    @Test void rejectedRequestRequiresReasonAndAllowsNewSubmission() throws Exception {
        long id = createLeave("employee", "2030-05-01", "2030-05-02");
        String manager = token("manager");
        mvc.perform(patch("/api/leave-requests/{id}/reject", id).header("Authorization", "Bearer " + manager)
            .contentType(MediaType.APPLICATION_JSON).content("{\"rejectionReason\":\"   \"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/leave-requests/{id}/reject", id).header("Authorization", "Bearer " + manager)
            .contentType(MediaType.APPLICATION_JSON).content("{\"rejectionReason\":\"Cần bàn giao công việc\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.approvedAt").isNotEmpty())
            .andExpect(jsonPath("$.approverId").isNumber()).andExpect(jsonPath("$.rejectionReason").isNotEmpty());
        createLeave("employee", "2030-05-01", "2030-05-02");
    }
    @Test void approvedDatesStillBlockOverlap() throws Exception {
        long id = createLeave("employee", "2030-06-01", "2030-06-03");
        mvc.perform(patch("/api/leave-requests/{id}/approve", id).header("Authorization", "Bearer " + token("manager"))).andExpect(status().isOk());
        mvc.perform(post("/api/leave-requests").header("Authorization", "Bearer " + token("employee"))
            .contentType(MediaType.APPLICATION_JSON).content(leaveBody("2030-06-02", "2030-06-04"))).andExpect(status().isConflict());
    }
    @Test void managerCannotApproveOwnRequest() throws Exception {
        var leave = new LeaveRequest();
        leave.setEmployee(employees.findByEmployeeCode("M001").orElseThrow());
        leave.setFromDate(LocalDate.of(2030, 7, 1)); leave.setToDate(LocalDate.of(2030, 7, 1)); leave.setReason("Test self approval");
        leaves.saveAndFlush(leave);
        mvc.perform(patch("/api/leave-requests/{id}/approve", leave.getId()).header("Authorization", "Bearer " + token("manager")))
            .andExpect(status().isForbidden());
    }
    @Test void historyAndEmployeeDirectoryRespectScope() throws Exception {
        createLeave("employee2", "2030-08-01", "2030-08-02");
        long ownId = createLeave("employee", "2030-08-01", "2030-08-02");
        mvc.perform(get("/api/leave-requests?status=PENDING&page=0&size=1&sort=id,desc")
            .header("Authorization", "Bearer " + token("employee")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(ownId));
        mvc.perform(get("/api/leave-requests").header("Authorization", "Bearer " + token("manager")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/employees").header("Authorization", "Bearer " + token("manager")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
    }
    @Test void authenticationAndDisabledAccountsReturn401() throws Exception {
        mvc.perform(get("/api/employees")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/api/employees").header("Authorization", "Bearer invalid")).andExpect(status().isUnauthorized());
        String employeeToken = token("employee");
        var employee = users.findByUsernameIgnoreCase("employee").orElseThrow();
        employee.setActive(false); users.saveAndFlush(employee);
        mvc.perform(get("/api/leave-requests").header("Authorization", "Bearer " + employeeToken)).andExpect(status().isUnauthorized());
    }
    @Test void departmentCodeUniqueAndPasswordsAreHashed() throws Exception {
        var admin = users.findByUsernameIgnoreCase("admin").orElseThrow();
        assertThat(admin.getPasswordHash()).isNotEqualTo("Demo@12345");
        assertThat(passwords.matches("Demo@12345", admin.getPasswordHash())).isTrue();
        mvc.perform(post("/api/departments").header("Authorization", "Bearer " + token("admin"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"it\",\"name\":\"Duplicate\",\"active\":true}"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DEPARTMENT_CODE_EXISTS"));
    }
    @Test void invalidSortAndInvalidStatusReturn400() throws Exception {
        String employee = token("employee");
        mvc.perform(get("/api/leave-requests?sort=passwordHash").header("Authorization", "Bearer " + employee)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/leave-requests?status=CANCELLED").header("Authorization", "Bearer " + employee)).andExpect(status().isBadRequest());
    }

    @Test @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentOverlappingSubmissionsOnlyCreateOneRequest() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        var manager = employees.findByEmployeeCode("M001").orElseThrow();
        String adminToken = token("admin");
        long employeeId = body(mvc.perform(post("/api/employees").header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("employeeCode", "C" + suffix,
                "fullName", "Concurrency Test", "email", suffix + "@example.test", "departmentId", manager.getDepartment().getId(),
                "managerId", manager.getId(), "active", true)))).andExpect(status().isCreated()).andReturn()).get("id").asLong();
        var executor = Executors.newFixedThreadPool(2);
        try {
            mvc.perform(post("/api/users").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", "c" + suffix, "password", "Demo@12345", "role", "EMPLOYEE", "employeeId", employeeId, "active", true))))
                .andExpect(status().isCreated());
            String employeeToken = token("c" + suffix);
            var gate = new CountDownLatch(1);
            Callable<Integer> submit = () -> {
                gate.await();
                return mvc.perform(post("/api/leave-requests").header("Authorization", "Bearer " + employeeToken)
                    .contentType(MediaType.APPLICATION_JSON).content(leaveBody("2031-01-01", "2031-01-02"))).andReturn().getResponse().getStatus();
            };
            var first = executor.submit(submit); var second = executor.submit(submit); gate.countDown();
            assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS))).containsExactlyInAnyOrder(201, 409);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_requests WHERE employee_id=?", Integer.class, employeeId)).isEqualTo(1);
        } finally {
            executor.shutdownNow();
            jdbc.update("DELETE FROM leave_requests WHERE employee_id=?", employeeId);
            jdbc.update("DELETE FROM users WHERE employee_id=?", employeeId);
            jdbc.update("DELETE FROM employees WHERE id=?", employeeId);
        }
    }
}
