package com.clinicflow.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; // Boot 4 package
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for all integration tests. Keep this configuration identical for
 * every subclass: Spring then reuses one application context, so the clean +
 * migrate in TestDatabaseConfig runs only once per test run.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabaseConfig.class)
public abstract class IntegrationTest {
}