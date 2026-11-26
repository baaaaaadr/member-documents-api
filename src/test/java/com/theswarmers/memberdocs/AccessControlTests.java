package com.theswarmers.memberdocs;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.theswarmers.memberdocs.member.Member;

/**
 * The isolation matrix: every document endpoint is called anonymously, by another member, by the
 * owner and by an administrator. Someone else's document must look exactly like a missing one
 * (404), so ids cannot be probed.
 */
class AccessControlTests extends ApiTestSupport {

	private String adminAuth;

	private String aliceAuth;

	private String bobAuth;

	private List<String> aliceDocuments;

	@BeforeEach
	void aliceHasAReceiptATicketAndACertificate() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		Member bob = member("bob@example.org", "Bob Dupont");
		this.adminAuth = login(admin("admin@example.org"));
		this.aliceAuth = login(alice);
		this.bobAuth = login(bob);

		long membershipId = recordMembership(this.adminAuth, alice.getId(), 2026, 5000);
		long eventId = createEvent(this.adminAuth, "Journée scientifique", 50);
		long registrationId = register(this.aliceAuth, eventId);
		byte[] ticket = this.mvc.perform(get("/api/registrations/{id}/ticket.png", registrationId)
			.header("Authorization", this.aliceAuth)).andReturn().getResponse().getContentAsByteArray();
		this.mvc.perform(post("/api/admin/check-ins").header("Authorization", this.adminAuth)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"code\": \"" + decodeQr(ticket) + "\"}")).andExpect(status().isOk());

		this.aliceDocuments = List.of("/api/memberships/" + membershipId + "/receipt.pdf",
				"/api/registrations/" + registrationId + "/ticket.png",
				"/api/registrations/" + registrationId + "/certificate.pdf");
	}

	@Test
	void anonymousCallersGet401() throws Exception {
		for (String url : this.aliceDocuments) {
			this.mvc.perform(get(url)).andExpect(status().isUnauthorized());
		}
	}

	@Test
	void anotherMemberGets404NotTheDocument() throws Exception {
		for (String url : this.aliceDocuments) {
			this.mvc.perform(get(url).header("Authorization", this.bobAuth)).andExpect(status().isNotFound());
		}
	}

	@Test
	void theOwnerAndAdministratorsGetTheDocument() throws Exception {
		for (String auth : List.of(this.aliceAuth, this.adminAuth)) {
			this.mvc.perform(get(this.aliceDocuments.get(0)).header("Authorization", auth))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF));
			this.mvc.perform(get(this.aliceDocuments.get(1)).header("Authorization", auth))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_PNG));
			this.mvc.perform(get(this.aliceDocuments.get(2)).header("Authorization", auth))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF));
		}
	}

	@Test
	void unknownIdsGet404() throws Exception {
		for (String url : List.of("/api/memberships/999999/receipt.pdf", "/api/registrations/999999/ticket.png",
				"/api/registrations/999999/certificate.pdf")) {
			this.mvc.perform(get(url).header("Authorization", this.aliceAuth)).andExpect(status().isNotFound());
		}
	}

	@Test
	void membersCannotUseAdministrationEndpoints() throws Exception {
		this.mvc.perform(post("/api/admin/events").header("Authorization", this.aliceAuth)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"x\", \"startsAt\": \"2099-01-01T10:00:00Z\", \"location\": \"x\", \"capacity\": 5}"))
			.andExpect(status().isForbidden());
		this.mvc.perform(post("/api/admin/memberships").header("Authorization", this.aliceAuth)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"memberId\": 1, \"year\": 2026, \"amountCents\": 1}"))
			.andExpect(status().isForbidden());
		this.mvc.perform(post("/api/admin/check-ins").header("Authorization", this.aliceAuth)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"code\": \"anything\"}"))
			.andExpect(status().isForbidden());
		this.mvc.perform(post("/api/admin/members").header("Authorization", this.aliceAuth)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email": "eve@example.org", "fullName": "Eve", "password": "a-long-password", "role": "ADMIN"}
					"""))
			.andExpect(status().isForbidden());
	}

}
