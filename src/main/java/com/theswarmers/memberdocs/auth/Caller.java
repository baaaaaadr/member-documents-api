package com.theswarmers.memberdocs.auth;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * The authenticated member behind a request, read from the validated JWT.
 */
public record Caller(long memberId, boolean admin) {

	public static Caller of(JwtAuthenticationToken authentication) {
		long memberId = Long.parseLong(authentication.getToken().getSubject());
		boolean admin = authentication.getAuthorities()
			.stream()
			.anyMatch((authority) -> "ROLE_ADMIN".equals(authority.getAuthority()));
		return new Caller(memberId, admin);
	}

	/**
	 * Members see their own documents; administrators see everyone's.
	 */
	public boolean canAccess(long ownerId) {
		return this.admin || this.memberId == ownerId;
	}

}
