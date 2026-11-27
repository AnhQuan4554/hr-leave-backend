package com.example.hrleavebackend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL:jdbc:mariadb://127.0.0.1:3307/hr_leave_test}")
class HrLeaveBackendApplicationTests {

@Test
void contextLoads() {
}

}
