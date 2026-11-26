package com.theswarmers.memberdocs.member;

import java.util.List;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.theswarmers.memberdocs.auth.Caller;
import com.theswarmers.memberdocs.event.EventService;
import com.theswarmers.memberdocs.event.EventViews.RegistrationView;
import com.theswarmers.memberdocs.membership.MembershipService;
import com.theswarmers.memberdocs.membership.MembershipView;

/**
 * The signed-in member's own space: profile, receipts and event registrations.
 */
@RestController
@RequestMapping("/api/me")
class MeController {

	private final MemberService memberService;

	private final MembershipService membershipService;

	private final EventService eventService;

	MeController(MemberService memberService, MembershipService membershipService, EventService eventService) {
		this.memberService = memberService;
		this.membershipService = membershipService;
		this.eventService = eventService;
	}

	@GetMapping
	MemberView profile(JwtAuthenticationToken authentication) {
		return this.memberService.get(Caller.of(authentication).memberId());
	}

	@GetMapping("/memberships")
	List<MembershipView> memberships(JwtAuthenticationToken authentication) {
		return this.membershipService.listFor(Caller.of(authentication).memberId());
	}

	@GetMapping("/registrations")
	List<RegistrationView> registrations(JwtAuthenticationToken authentication) {
		return this.eventService.registrationsOf(Caller.of(authentication).memberId());
	}

}
