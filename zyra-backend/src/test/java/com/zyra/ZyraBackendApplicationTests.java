package com.zyra;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.zyra.guard.TestDatabaseSafetyGuard;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseSafetyGuard.class)
class ZyraBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}

