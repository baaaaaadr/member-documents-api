package com.theswarmers.memberdocs.member;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {

	/**
	 * @param email an email already normalized with {@link Member#normalizeEmail(String)}
	 */
	Optional<Member> findByEmail(String email);

	boolean existsByEmail(String email);

}
