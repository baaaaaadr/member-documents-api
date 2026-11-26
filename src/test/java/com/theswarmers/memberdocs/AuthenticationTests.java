package com.theswarmers.memberdocs;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.theswarmers.memberdocs.member.Member;

class AuthenticationTests extends ApiTestSupport {

	@Test
	void aMemberSignsInAndReadsTheirProfile() throws Exception {
		Member alice = member("Alice@Example.org", "Alice Martin");

		this.mvc.perform(get("/api/me").header("Authorization", login(alice)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("alice@example.org"))
			.andExpect(jsonPath("$.fullName").value("Alice Martin"))
			.andExpect(jsonPath("$.role").value("MEMBER"));
	}

	@Test
	void wrongPasswordAndUnknownEmailGetTheSameAnswer() throws Exception {
		member("alice@example.org", "Alice Martin");

		for (String email : new String[] { "alice@example.org", "nobody@example.org" }) {
			this.mvc
				.perform(post("/api/auth/token").contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"email": "%s", "password": "not-the-password"}
							""".formatted(email)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Invalid email or password"));
		}
	}

	@Test
	void requestsWithoutAValidTokenAreRejected() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		String token = login(alice);
		String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

		this.mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
		this.mvc.perform(get("/api/me").header("Authorization", tampered)).andExpect(status().isUnauthorized());
		this.mvc.perform(get("/api/me").header("Authorization", "Bearer not-a-jwt"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void malformedSignInRequestsAreRejectedWithAProblemDetail() throws Exception {
		this.mvc.perform(post("/api/auth/token").contentType(MediaType.APPLICATION_JSON).content("{\"email\": \"\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400));
	}

}
