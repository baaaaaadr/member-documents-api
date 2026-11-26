package com.theswarmers.memberdocs.event;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RegistrationRepository extends JpaRepository<Registration, Long> {

	boolean existsByEvent_IdAndMember_Id(Long eventId, Long memberId);

	long countByEvent_Id(Long eventId);

	Optional<Registration> findByCheckinCode(UUID checkinCode);

	@Query("select r from Registration r join fetch r.event where r.member.id = :memberId order by r.event.startsAt")
	List<Registration> findForMember(@Param("memberId") Long memberId);

	@Query("select r.event.id as eventId, count(r) as taken from Registration r group by r.event.id")
	List<SeatCount> countSeatsByEvent();

	interface SeatCount {

		Long getEventId();

		long getTaken();

	}

}
