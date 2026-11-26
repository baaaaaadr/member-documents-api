package com.theswarmers.memberdocs.member;

import java.net.URI;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/members")
class AdminMemberController {

	private final MemberService memberService;

	AdminMemberController(MemberService memberService) {
		this.memberService = memberService;
	}

	@PostMapping
	ResponseEntity<MemberView> create(@Valid @RequestBody CreateMemberRequest request) {
		MemberView created = this.memberService.create(request.email(), request.fullName(), request.password(),
				request.role());
		return ResponseEntity.created(URI.create("/api/admin/members/" + created.id())).body(created);
	}

	record CreateMemberRequest(@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(max = 200) String fullName, @NotBlank @Size(min = 12, max = 128) String password,
			@NotNull Role role) {
	}

}
