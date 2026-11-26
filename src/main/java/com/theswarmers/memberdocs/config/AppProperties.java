package com.theswarmers.memberdocs.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application settings, bound from the {@code app.*} properties.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Organisation organisation, BootstrapAdmin bootstrapAdmin) {

	/**
	 * @param secret HMAC secret used to sign access tokens (at least 32 bytes). When blank, a
	 * random key is generated at startup, which is fine for local runs only.
	 * @param ttl lifetime of an access token
	 */
	public record Jwt(String secret, Duration ttl) {
	}

	/**
	 * Name and city printed on receipts and certificates.
	 */
	public record Organisation(String name, String city) {
	}

	/**
	 * First administrator, created at startup when the email is set and unknown.
	 */
	public record BootstrapAdmin(String email, String password, String fullName) {
	}

}
