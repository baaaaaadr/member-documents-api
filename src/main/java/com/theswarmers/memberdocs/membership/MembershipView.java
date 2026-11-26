package com.theswarmers.memberdocs.membership;

import java.time.Instant;

public record MembershipView(long id, long memberId, int year, int amountCents, Instant paidAt,
		String receiptNumber) {

	static MembershipView of(Membership membership) {
		return new MembershipView(membership.getId(), membership.getMember().getId(), membership.getYear(),
				membership.getAmountCents(), membership.getPaidAt(), membership.getReceiptNumber());
	}

}
