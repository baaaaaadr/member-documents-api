package com.theswarmers.memberdocs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.theswarmers.memberdocs.member.Member;

class CheckInAndCertificateTests extends ApiTestSupport {

	private String adminAuth;

	private String aliceAuth;

	private long registrationId;

	@BeforeEach
	void aliceIsRegistered() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		this.adminAuth = login(admin("admin@example.org"));
		this.aliceAuth = login(alice);
		long eventId = createEvent(this.adminAuth, "Journée scientifique", 100);
		this.registrationId = register(this.aliceAuth, eventId);
	}

	@Test
	void theTicketIsAQrCodeThatChecksTheMemberInOnce() throws Exception {
		String code = decodeQr(ticket());

		checkIn(code).andExpect(status().isOk())
			.andExpect(jsonPath("$.memberName").value("Alice Martin"))
			.andExpect(jsonPath("$.eventTitle").value("Journée scientifique"))
			.andExpect(jsonPath("$.alreadyCheckedIn").value(false));
		checkIn(code).andExpect(status().isOk()).andExpect(jsonPath("$.alreadyCheckedIn").value(true));
	}

	@Test
	void unknownOrMalformedCodesAreRejected() throws Exception {
		checkIn("3f1c2d0e-0000-4000-8000-000000000000").andExpect(status().isNotFound());
		checkIn("not-a-code").andExpect(status().isNotFound());
	}

	@Test
	void theCertificateIsOnlyIssuedAfterCheckIn() throws Exception {
		this.mvc.perform(get("/api/registrations/{id}/certificate.pdf", this.registrationId)
			.header("Authorization", this.aliceAuth))
			.andExpect(status().isConflict());

		checkIn(decodeQr(ticket())).andExpect(status().isOk());

		byte[] pdf = this.mvc
			.perform(get("/api/registrations/{id}/certificate.pdf", this.registrationId)
				.header("Authorization", this.aliceAuth))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsByteArray();
		assertThat(pdfText(pdf)).contains("Attestation de participation", "Alice Martin", "Journée scientifique",
				"Bruxelles");
	}

	private byte[] ticket() throws Exception {
		return this.mvc
			.perform(get("/api/registrations/{id}/ticket.png", this.registrationId).header("Authorization",
					this.aliceAuth))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsByteArray();
	}

	private ResultActions checkIn(String code) throws Exception {
		return this.mvc.perform(post("/api/admin/check-ins").header("Authorization", this.adminAuth)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"code\": \"" + code + "\"}"));
	}

}
