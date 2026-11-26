package com.theswarmers.memberdocs.event;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "events")
public class Event {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String title;

	@Column(name = "starts_at", nullable = false)
	private Instant startsAt;

	@Column(nullable = false)
	private String location;

	@Column(nullable = false)
	private int capacity;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Event() {
	}

	Event(String title, Instant startsAt, String location, int capacity) {
		this.title = title.trim();
		this.startsAt = startsAt;
		this.location = location.trim();
		this.capacity = capacity;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public Long getId() {
		return this.id;
	}

	public String getTitle() {
		return this.title;
	}

	public Instant getStartsAt() {
		return this.startsAt;
	}

	public String getLocation() {
		return this.location;
	}

	public int getCapacity() {
		return this.capacity;
	}

}
