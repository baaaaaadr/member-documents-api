package com.theswarmers.memberdocs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.theswarmers.memberdocs.auth.Caller;
import com.theswarmers.memberdocs.event.EventService;
import com.theswarmers.memberdocs.member.Member;
import com.theswarmers.memberdocs.web.ConflictException;

class EventRegistrationTests extends ApiTestSupport {

	@Autowired
	private EventService eventService;

	private String adminAuth;

	@BeforeEach
	void signInAsAdmin() throws Exception {
		this.adminAuth = login(admin("admin@example.org"));
	}

	@Test
	void membersSeeEventsWithTheSeatsLeft() throws Exception {
		Member alice = member("alice@example.org", "Alice Martin");
		long eventId = createEvent(this.adminAuth, "Formation qualité", 3);
		String aliceAuth = login(alice);
		register(aliceAuth, eventId);

		this.mvc.perform(get("/api/events").header("Authorization", aliceAuth))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].title").value("Formation qualité"))
			.andExpect(jsonPath("$[0].capacity").value(3))
			.andExpect(jsonPath("$[0].seatsLeft").value(2));
		this.mvc.perform(get("/api/me/registrations").header("Authorization", aliceAuth))
			.andExpect(jsonPath("$[0].eventTitle").value("Formation qualité"))
			.andExpect(jsonPath("$[0].checkedInAt").doesNotExist());
	}

	@Test
	void registeringTwiceOrForAFullEventIsRefused() throws Exception {
		long eventId = createEvent(this.adminAuth, "Atelier", 1);
		String aliceAuth = login(member("alice@example.org", "Alice Martin"));
		String bobAuth = login(member("bob@example.org", "Bob Dupont"));
		register(aliceAuth, eventId);

		this.mvc.perform(post("/api/events/{id}/registrations", eventId).header("Authorization", aliceAuth))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("You are already registered for this event"));
		this.mvc.perform(post("/api/events/{id}/registrations", eventId).header("Authorization", bobAuth))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("This event is full"));
		this.mvc.perform(post("/api/events/{id}/registrations", 999999).header("Authorization", bobAuth))
			.andExpect(status().isNotFound());
	}

	@Test
	void eventsInThePastCannotBeCreated() throws Exception {
		this.mvc.perform(post("/api/admin/events").header("Authorization", this.adminAuth)
			.contentType("application/json")
			.content("{\"title\": \"Hier\", \"startsAt\": \"2020-01-01T10:00:00Z\", \"location\": \"x\", \"capacity\": 5}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void theLastSeatsCannotBeOversoldUnderConcurrentRegistrations() throws Exception {
		int seats = 5;
		int candidates = 20;
		long eventId = createEvent(this.adminAuth, "Congrès annuel", seats);
		List<Long> memberIds = new ArrayList<>();
		for (int i = 0; i < candidates; i++) {
			memberIds.add(member("member" + i + "@example.org", "Member " + i).getId());
		}

		List<Callable<Boolean>> attempts = memberIds.stream().<Callable<Boolean>>map((memberId) -> () -> {
			try {
				this.eventService.register(eventId, new Caller(memberId, false));
				return true;
			}
			catch (ConflictException full) {
				return false;
			}
		}).toList();
		int accepted = 0;
		try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
			for (Future<Boolean> result : pool.invokeAll(attempts)) {
				accepted += result.get() ? 1 : 0;
			}
		}

		assertThat(accepted).isEqualTo(seats);
		assertThat(this.eventService.list().get(0).seatsLeft()).isZero();
	}

}
