package com.theswarmers.memberdocs.event;

import java.net.URI;
import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.theswarmers.memberdocs.auth.Caller;
import com.theswarmers.memberdocs.event.EventViews.CheckInView;
import com.theswarmers.memberdocs.event.EventViews.EventView;
import com.theswarmers.memberdocs.event.EventViews.RegistrationView;

@RestController
class EventController {

	private final EventService eventService;

	EventController(EventService eventService) {
		this.eventService = eventService;
	}

	@GetMapping("/api/events")
	List<EventView> list() {
		return this.eventService.list();
	}

	@PostMapping("/api/admin/events")
	ResponseEntity<EventView> create(@Valid @RequestBody CreateEventRequest request) {
		EventView created = this.eventService.create(request.title(), request.startsAt(), request.location(),
				request.capacity());
		return ResponseEntity.created(URI.create("/api/events/" + created.id())).body(created);
	}

	@PostMapping("/api/events/{eventId}/registrations")
	ResponseEntity<RegistrationView> register(@PathVariable long eventId, JwtAuthenticationToken authentication) {
		RegistrationView created = this.eventService.register(eventId, Caller.of(authentication));
		return ResponseEntity.created(URI.create("/api/registrations/" + created.id() + "/ticket.png")).body(created);
	}

	@GetMapping("/api/registrations/{id}/ticket.png")
	ResponseEntity<byte[]> ticket(@PathVariable long id, JwtAuthenticationToken authentication) {
		return this.eventService.ticket(id, Caller.of(authentication)).toResponse();
	}

	@GetMapping("/api/registrations/{id}/certificate.pdf")
	ResponseEntity<byte[]> certificate(@PathVariable long id, JwtAuthenticationToken authentication) {
		return this.eventService.certificate(id, Caller.of(authentication)).toResponse();
	}

	@PostMapping("/api/admin/check-ins")
	CheckInView checkIn(@Valid @RequestBody CheckInRequest request) {
		return this.eventService.checkIn(request.code());
	}

	record CreateEventRequest(@NotBlank @Size(max = 200) String title, @NotNull @Future Instant startsAt,
			@NotBlank @Size(max = 200) String location, @Min(1) @Max(10_000) int capacity) {
	}

	record CheckInRequest(@NotBlank @Size(max = 64) String code) {
	}

}
