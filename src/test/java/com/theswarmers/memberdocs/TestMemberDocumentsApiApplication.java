package com.theswarmers.memberdocs;

import org.springframework.boot.SpringApplication;

/**
 * Runs the API locally against a throwaway PostgreSQL container: {@code ./mvnw spring-boot:test-run}.
 * The demo administrator below exists only in that container.
 */
public class TestMemberDocumentsApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(MemberDocumentsApiApplication::main)
			.with(TestcontainersConfiguration.class)
			.run("--app.bootstrap-admin.email=admin@demo.local", "--app.bootstrap-admin.password=demo-admin-password");
	}

}
