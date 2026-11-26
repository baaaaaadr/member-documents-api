package com.theswarmers.memberdocs.member;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.theswarmers.memberdocs.web.ConflictException;
import com.theswarmers.memberdocs.web.NotFoundException;

@Service
public class MemberService {

	private final MemberRepository members;

	private final PasswordEncoder passwordEncoder;

	MemberService(MemberRepository members, PasswordEncoder passwordEncoder) {
		this.members = members;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public MemberView create(String email, String fullName, String rawPassword, Role role) {
		String normalized = Member.normalizeEmail(email);
		if (this.members.existsByEmail(normalized)) {
			throw new ConflictException("A member with this email already exists");
		}
		Member member = new Member(normalized, fullName, this.passwordEncoder.encode(rawPassword), role);
		return MemberView.of(this.members.save(member));
	}

	@Transactional(readOnly = true)
	public MemberView get(long memberId) {
		return this.members.findById(memberId)
			.map(MemberView::of)
			.orElseThrow(() -> new NotFoundException("Member not found"));
	}

}
