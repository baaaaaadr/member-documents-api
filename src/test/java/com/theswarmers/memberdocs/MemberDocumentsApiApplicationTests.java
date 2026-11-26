package com.theswarmers.memberdocs;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class MemberDocumentsApiApplicationTests {

	@Test
	void contextLoadsAndFlywaySchemaMatchesTheEntities() {
		// Startup runs the Flyway migrations, then Hibernate validates every entity against them.
	}

}
