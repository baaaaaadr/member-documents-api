package com.theswarmers.memberdocs.event;

import java.time.Instant;

/**
 * JSON shapes returned by the event endpoints.
 */
public final class EventViews {

	private EventViews() {
	}

	public record EventView(long id, String title, Instant startsAt, String location, int capacity, long seatsLeft) {

		static EventView of(Event event, long taken) {
			return new EventView(event.getId(), event.getTitle(), event.getStartsAt(), event.getLocation(),
					event.getCapacity(), Math.max(0, event.getCapacity() - taken));
		}

	}

	public record RegistrationView(long id, long eventId, String eventTitle, Instant startsAt, Instant registeredAt,
			Instant checkedInAt) {

		static RegistrationView of(Registration registration) {
			Event event = registration.getEvent();
			return new RegistrationView(registration.getId(), event.getId(), event.getTitle(), event.getStartsAt(),
					registration.getRegisteredAt(), registration.getCheckedInAt());
		}

	}

	public record CheckInView(long registrationId, String memberName, String eventTitle, boolean alreadyCheckedIn,
			Instant checkedInAt) {
	}

}
