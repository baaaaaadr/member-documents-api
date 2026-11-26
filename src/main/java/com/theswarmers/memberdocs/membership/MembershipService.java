package com.theswarmers.memberdocs.membership;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.theswarmers.memberdocs.auth.Caller;
import com.theswarmers.memberdocs.document.DocumentRenderer;
import com.theswarmers.memberdocs.document.FileContent;
import com.theswarmers.memberdocs.member.Member;
import com.theswarmers.memberdocs.member.MemberRepository;
import com.theswarmers.memberdocs.web.ConflictException;
import com.theswarmers.memberdocs.web.NotFoundException;

@Service
public class MembershipService {

	private final MembershipRepository memberships;

	private final MemberRepository members;

	private final ReceiptNumbers receiptNumbers;

	private final DocumentRenderer documents;

	MembershipService(MembershipRepository memberships, MemberRepository members, ReceiptNumbers receiptNumbers,
			DocumentRenderer documents) {
		this.memberships = memberships;
		this.members = members;
		this.receiptNumbers = receiptNumbers;
		this.documents = documents;
	}

	/**
	 * Records a paid membership and assigns the next receipt number of that year.
	 */
	@Transactional
	public MembershipView recordPayment(long memberId, int year, int amountCents) {
		Member member = this.members.findById(memberId).orElseThrow(() -> new NotFoundException("Member not found"));
		if (this.memberships.existsByMember_IdAndYear(memberId, year)) {
			throw new ConflictException("A membership is already recorded for " + year);
		}
		String receiptNumber = this.receiptNumbers.next(year);
		Membership membership = new Membership(member, year, amountCents,
				Instant.now().truncatedTo(ChronoUnit.MICROS), receiptNumber);
		return MembershipView.of(this.memberships.save(membership));
	}

	@Transactional(readOnly = true)
	public List<MembershipView> listFor(long memberId) {
		return this.memberships.findByMember_IdOrderByYearDesc(memberId).stream().map(MembershipView::of).toList();
	}

	/**
	 * The receipt of a membership the caller may see. Someone else's receipt answers 404, exactly
	 * like a receipt that does not exist.
	 */
	@Transactional(readOnly = true)
	public FileContent receipt(long membershipId, Caller caller) {
		Membership membership = this.memberships.findById(membershipId)
			.filter((candidate) -> caller.canAccess(candidate.getMember().getId()))
			.orElseThrow(() -> new NotFoundException("Membership not found"));
		return this.documents.receipt(membership);
	}

}
