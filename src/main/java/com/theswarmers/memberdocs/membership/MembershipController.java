package com.theswarmers.memberdocs.membership;

import java.net.URI;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.theswarmers.memberdocs.auth.Caller;
import com.theswarmers.memberdocs.document.FileContent;

@RestController
class MembershipController {

	private final MembershipService membershipService;

	MembershipController(MembershipService membershipService) {
		this.membershipService = membershipService;
	}

	@PostMapping("/api/admin/memberships")
	ResponseEntity<MembershipView> recordPayment(@Valid @RequestBody RecordPaymentRequest request) {
		MembershipView created = this.membershipService.recordPayment(request.memberId(), request.year(),
				request.amountCents());
		return ResponseEntity.created(URI.create("/api/memberships/" + created.id() + "/receipt.pdf")).body(created);
	}

	@GetMapping("/api/memberships/{id}/receipt.pdf")
	ResponseEntity<byte[]> receipt(@PathVariable long id, JwtAuthenticationToken authentication) {
		FileContent file = this.membershipService.receipt(id, Caller.of(authentication));
		return file.toResponse();
	}

	record RecordPaymentRequest(@Positive long memberId, @Min(2000) @Max(2100) int year,
			@Positive @Max(10_000_00) int amountCents) {
	}

}
