package com.theswarmers.memberdocs.member;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.theswarmers.memberdocs.config.AppProperties;

/**
 * Creates the first administrator from configuration, so a fresh database is usable without
 * manual SQL. Does nothing when the email is not configured or already exists.
 */
@Component
class BootstrapAdminRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

	private final AppProperties.BootstrapAdmin settings;

	private final MemberRepository members;

	private final MemberService memberService;

	BootstrapAdminRunner(AppProperties properties, MemberRepository members, MemberService memberService) {
		this.settings = properties.bootstrapAdmin();
		this.members = members;
		this.memberService = memberService;
	}

	@Override
	public void run(ApplicationArguments args) {
		String email = this.settings.email();
		if (email == null || email.isBlank() || this.members.existsByEmail(Member.normalizeEmail(email))) {
			return;
		}
		String password = this.settings.password();
		if (password == null || password.length() < 12) {
			throw new IllegalStateException("app.bootstrap-admin.password must be at least 12 characters long");
		}
		this.memberService.create(email, this.settings.fullName(), password, Role.ADMIN);
		log.info("Bootstrap administrator created: {}", Member.normalizeEmail(email));
	}

}
