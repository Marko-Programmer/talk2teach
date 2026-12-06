package com.marko.talk2teach;

import com.marko.talk2teach.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class Talk2teachApplicationTests extends IntegrationTest {

	@Test
	@DisplayName("Application starts and Flyway migrations apply on a clean PostgreSQL")
	void contextLoads() {
	}

}
