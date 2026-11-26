package com.theswarmers.memberdocs.membership;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface MembershipRepository extends JpaRepository<Membership, Long> {

	boolean existsByMember_IdAndYear(Long memberId, int year);

	List<Membership> findByMember_IdOrderByYearDesc(Long memberId);

}
