package com.theswarmers.memberdocs.member;

public record MemberView(long id, String email, String fullName, Role role) {

	static MemberView of(Member member) {
		return new MemberView(member.getId(), member.getEmail(), member.getFullName(), member.getRole());
	}

}
