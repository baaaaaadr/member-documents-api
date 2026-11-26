package com.theswarmers.memberdocs.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.theswarmers.memberdocs.config.AppProperties;
import com.theswarmers.memberdocs.member.Member;

@Service
class TokenService {

	private final JwtEncoder encoder;

	private final Duration ttl;

	TokenService(JwtEncoder encoder, AppProperties properties) {
		this.encoder = encoder;
		this.ttl = properties.jwt().ttl();
	}

	TokenResponse issue(Member member) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer("member-documents-api")
			.issuedAt(now)
			.expiresAt(now.plus(this.ttl))
			.subject(String.valueOf(member.getId()))
			.claim("roles", List.of(member.getRole().name()))
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = this.encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new TokenResponse(token, "Bearer", this.ttl.toSeconds());
	}

	record TokenResponse(String accessToken, String tokenType, long expiresIn) {
	}

}
