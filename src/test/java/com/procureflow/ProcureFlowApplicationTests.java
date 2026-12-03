package com.procureflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"app.jwt.secret=test-only-jwt-secret-for-context-loading-123456",
		"app.bootstrap.admin.enabled=false"
})
class ProcureFlowApplicationTests {

	@Test
	void contextLoads() {
	}

}
