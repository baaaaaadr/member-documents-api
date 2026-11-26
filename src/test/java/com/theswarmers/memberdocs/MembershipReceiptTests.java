package com.theswarmers.memberdocs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.theswarmers.memberdocs.member.Member;

class MembershipReceiptTests extends ApiTestSupport {

	private String adminAuth;

	@BeforeEach
	void signInAsAdmin() throws Exception {
		this.adminAuth = login(admin("admin@example.org"));
	}

	@Test
	void receiptNumbersFollowEachOtherWithinAYearAndRestartTheNextYear() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		Member bob = member("bob@example.org", "Bob Dupont");

		recordMembership(this.adminAuth, alice.getId(), 2026, 5000);
		recordMembership(this.adminAuth, bob.getId(), 2026, 5000);
		recordMembership(this.adminAuth, alice.getId(), 2027, 5500);

		this.mvc.perform(get("/api/me/memberships").header("Authorization", login(alice)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].year").value(2027))
			.andExpect(jsonPath("$[0].receiptNumber").value("R-2027-0001"))
			.andExpect(jsonPath("$[1].receiptNumber").value("R-2026-0001"));
		this.mvc.perform(get("/api/me/memberships").header("Authorization", login(bob)))
			.andExpect(jsonPath("$[0].receiptNumber").value("R-2026-0002"));
	}

	@Test
	void theReceiptPdfCarriesTheMemberTheAmountAndTheNumber() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		long membershipId = recordMembership(this.adminAuth, alice.getId(), 2026, 5000);

		byte[] pdf = this.mvc
			.perform(get("/api/memberships/{id}/receipt.pdf", membershipId).header("Authorization", login(alice)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsByteArray();

		assertThat(pdfText(pdf)).contains("Association de démonstration", "Bruxelles", "Reçu de cotisation",
				"R-2026-0001", "Alice Martin", "Année 2026", "50,00 €");
	}

	@Test
	void aSecondPaymentForTheSameYearIsRefused() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		recordMembership(this.adminAuth, alice.getId(), 2026, 5000);

		this.mvc
			.perform(post("/api/admin/memberships").header("Authorization", this.adminAuth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"memberId\": %d, \"year\": 2026, \"amountCents\": 5000}".formatted(alice.getId())))
			.andExpect(status().isConflict());
	}

	@Test
	void paymentsForUnknownMembersOrWithInvalidAmountsAreRefused() throws Exception {
		this.mvc
			.perform(post("/api/admin/memberships").header("Authorization", this.adminAuth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"memberId\": 424242, \"year\": 2026, \"amountCents\": 5000}"))
			.andExpect(status().isNotFound());
		this.mvc
			.perform(post("/api/admin/memberships").header("Authorization", this.adminAuth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"memberId\": 1, \"year\": 2026, \"amountCents\": 0}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void namesOutsideTheBuiltInFontStillProduceAReceipt() throws Exception {
		Member member = member("lukasz@example.org", "Łukasz Żółć");
		long membershipId = recordMembership(this.adminAuth, member.getId(), 2026, 5000);

		byte[] pdf = this.mvc
			.perform(get("/api/memberships/{id}/receipt.pdf", membershipId).header("Authorization", this.adminAuth))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsByteArray();

		assertThat(pdfText(pdf)).contains("R-2026-0001");
	}

}
