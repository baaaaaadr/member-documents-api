package com.theswarmers.memberdocs.membership;

import java.time.Instant;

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
 * A yearly membership fee, paid and acknowledged by a numbered receipt.
 */
@Entity
@Table(name = "memberships")
public class Membership {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "member_id")
	private Member member;

	@Column(name = "membership_year", nullable = false)
	private int year;

	@Column(name = "amount_cents", nullable = false)
	private int amountCents;

	@Column(name = "paid_at", nullable = false)
	private Instant paidAt;

	@Column(name = "receipt_number", nullable = false, unique = true)
	private String receiptNumber;

	protected Membership() {
	}

	Membership(Member member, int year, int amountCents, Instant paidAt, String receiptNumber) {
		this.member = member;
		this.year = year;
		this.amountCents = amountCents;
		this.paidAt = paidAt;
		this.receiptNumber = receiptNumber;
	}

	public Long getId() {
		return this.id;
	}

	public Member getMember() {
		return this.member;
	}

	public int getYear() {
		return this.year;
	}

	public int getAmountCents() {
		return this.amountCents;
	}

	public Instant getPaidAt() {
		return this.paidAt;
	}

	public String getReceiptNumber() {
		return this.receiptNumber;
	}

}
