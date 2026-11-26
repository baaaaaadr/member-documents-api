package com.theswarmers.memberdocs.event;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.theswarmers.memberdocs.member.Member;

/**
 * A member's seat at an event. The random check-in code is what the QR ticket carries: it is
 * unguessable (122 random bits) and is only shown to the member and to administrators.
 */
@Entity
@Table(name = "registrations")
public class Registration {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "event_id")
	private Event event;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "member_id")
	private Member member;

	@Column(name = "checkin_code", nullable = false, unique = true)
	private UUID checkinCode;

	@Column(name = "registered_at", nullable = false)
	private Instant registeredAt;

	@Column(name = "checked_in_at")
	private Instant checkedInAt;

	protected Registration() {
	}

	Registration(Event event, Member member) {
		this.event = event;
		this.member = member;
		this.checkinCode = UUID.randomUUID();
		this.registeredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/**
	 * Timestamps are kept to the microsecond, PostgreSQL's precision, so the API returns the same
	 * value before and after a round trip to the database.
	 * @return {@code false} if the member had already been checked in (scanning twice is harmless)
	 */
	boolean checkIn(Instant at) {
		if (this.checkedInAt != null) {
			return false;
		}
		this.checkedInAt = at.truncatedTo(ChronoUnit.MICROS);
		return true;
	}

	public Long getId() {
		return this.id;
	}

	public Event getEvent() {
		return this.event;
	}

	public Member getMember() {
		return this.member;
	}

	public UUID getCheckinCode() {
		return this.checkinCode;
	}

	public Instant getRegisteredAt() {
		return this.registeredAt;
	}

	public Instant getCheckedInAt() {
		return this.checkedInAt;
	}

}
