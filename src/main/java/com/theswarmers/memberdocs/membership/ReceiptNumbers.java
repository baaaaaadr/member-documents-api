package com.theswarmers.memberdocs.membership;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Gap-free receipt numbers per year (R-2026-0001, R-2026-0002, ...).
 *
 * <p>The upsert increments the counter row atomically and locks it until the surrounding
 * transaction ends, so two concurrent payments can never get the same number, and a rolled-back
 * payment gives its number back.
 */
@Component
class ReceiptNumbers {

	private final JdbcClient jdbc;

	ReceiptNumbers(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	String next(int year) {
		long value = this.jdbc.sql("""
				insert into receipt_counters (counter_year, last_value) values (:year, 1)
				on conflict (counter_year) do update set last_value = receipt_counters.last_value + 1
				returning last_value
				""").param("year", year).query(Long.class).single();
		return "R-%d-%04d".formatted(year, value);
	}

}
