package com.theswarmers.memberdocs.auth;

import java.util.Optional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.theswarmers.memberdocs.member.Member;
import com.theswarmers.memberdocs.member.MemberRepository;
import com.theswarmers.memberdocs.web.InvalidCredentialsException;

@RestController
@RequestMapping("/api/auth")
class AuthController {

	private final MemberRepository members;

	private final PasswordEncoder passwordEncoder;

	private final TokenService tokens;

	/**
	 * Compared against when the email is unknown, so both failure paths cost the same time and
	 * do not reveal which emails exist.
	 */
	private final String dummyHash;

	AuthController(MemberRepository members, PasswordEncoder passwordEncoder, TokenService tokens) {
		this.members = members;
		this.passwordEncoder = passwordEncoder;
		this.tokens = tokens;
		this.dummyHash = passwordEncoder.encode("timing-equaliser-not-a-real-password");
	}

	@PostMapping("/token")
	TokenService.TokenResponse token(@Valid @RequestBody TokenRequest request) {
		Optional<Member> member = this.members.findByEmail(Member.normalizeEmail(request.email()));
		String hash = member.map(Member::getPasswordHash).orElse(this.dummyHash);
		boolean matches = this.passwordEncoder.matches(request.password(), hash);
		if (member.isEmpty() || !matches) {
			throw new InvalidCredentialsException();
		}
		return this.tokens.issue(member.get());
	}

	record TokenRequest(@NotBlank String email, @NotBlank String password) {
	}

}
