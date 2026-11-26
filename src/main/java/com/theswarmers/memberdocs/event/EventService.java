package com.theswarmers.memberdocs.event;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.theswarmers.memberdocs.auth.Caller;
import com.theswarmers.memberdocs.document.DocumentRenderer;
import com.theswarmers.memberdocs.document.FileContent;
import com.theswarmers.memberdocs.document.QrCodes;
import com.theswarmers.memberdocs.event.EventViews.CheckInView;
import com.theswarmers.memberdocs.event.EventViews.EventView;
import com.theswarmers.memberdocs.event.EventViews.RegistrationView;
import com.theswarmers.memberdocs.member.MemberRepository;
import com.theswarmers.memberdocs.web.ConflictException;
import com.theswarmers.memberdocs.web.NotFoundException;

@Service
public class EventService {

	private final EventRepository events;

	private final RegistrationRepository registrations;

	private final MemberRepository members;

	private final DocumentRenderer documents;

	private final QrCodes qrCodes;

	EventService(EventRepository events, RegistrationRepository registrations, MemberRepository members,
			DocumentRenderer documents, QrCodes qrCodes) {
		this.events = events;
		this.registrations = registrations;
		this.members = members;
		this.documents = documents;
		this.qrCodes = qrCodes;
	}

	@Transactional
	public EventView create(String title, Instant startsAt, String location, int capacity) {
		return EventView.of(this.events.save(new Event(title, startsAt, location, capacity)), 0);
	}

	@Transactional(readOnly = true)
	public List<EventView> list() {
		Map<Long, Long> taken = this.registrations.countSeatsByEvent()
			.stream()
			.collect(Collectors.toMap(RegistrationRepository.SeatCount::getEventId,
					RegistrationRepository.SeatCount::getTaken));
		return this.events.findAll(Sort.by("startsAt"))
			.stream()
			.map((event) -> EventView.of(event, taken.getOrDefault(event.getId(), 0L)))
			.toList();
	}

	/**
	 * Registers the caller. The event row is locked for the duration of the transaction, so the
	 * last seat cannot be given twice even under concurrent requests.
	 */
	@Transactional
	public RegistrationView register(long eventId, Caller caller) {
		Event event = this.events.findByIdForUpdate(eventId)
			.orElseThrow(() -> new NotFoundException("Event not found"));
		if (this.registrations.existsByEvent_IdAndMember_Id(eventId, caller.memberId())) {
			throw new ConflictException("You are already registered for this event");
		}
		if (this.registrations.countByEvent_Id(eventId) >= event.getCapacity()) {
			throw new ConflictException("This event is full");
		}
		Registration registration = new Registration(event, this.members.getReferenceById(caller.memberId()));
		return RegistrationView.of(this.registrations.save(registration));
	}

	@Transactional(readOnly = true)
	public List<RegistrationView> registrationsOf(long memberId) {
		return this.registrations.findForMember(memberId).stream().map(RegistrationView::of).toList();
	}

	@Transactional(readOnly = true)
	public FileContent ticket(long registrationId, Caller caller) {
		Registration registration = visibleRegistration(registrationId, caller);
		return this.qrCodes.png("billet-" + registration.getId() + ".png", registration.getCheckinCode().toString());
	}

	/**
	 * Called by the door scanner. Unknown or malformed codes answer 404; a second scan is
	 * accepted and reported as such.
	 */
	@Transactional
	public CheckInView checkIn(String code) {
		UUID checkinCode;
		try {
			checkinCode = UUID.fromString(code.trim());
		}
		catch (IllegalArgumentException ex) {
			throw new NotFoundException("Unknown check-in code");
		}
		Registration registration = this.registrations.findByCheckinCode(checkinCode)
			.orElseThrow(() -> new NotFoundException("Unknown check-in code"));
		boolean firstScan = registration.checkIn(Instant.now());
		return new CheckInView(registration.getId(), registration.getMember().getFullName(),
				registration.getEvent().getTitle(), !firstScan, registration.getCheckedInAt());
	}

	@Transactional(readOnly = true)
	public FileContent certificate(long registrationId, Caller caller) {
		Registration registration = visibleRegistration(registrationId, caller);
		if (registration.getCheckedInAt() == null) {
			throw new ConflictException("The certificate is available once your attendance has been recorded");
		}
		return this.documents.certificate(registration);
	}

	private Registration visibleRegistration(long registrationId, Caller caller) {
		return this.registrations.findById(registrationId)
			.filter((registration) -> caller.canAccess(registration.getMember().getId()))
			.orElseThrow(() -> new NotFoundException("Registration not found"));
	}

}
