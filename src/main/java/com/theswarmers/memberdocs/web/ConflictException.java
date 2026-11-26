package com.theswarmers.memberdocs.web;

/**
 * The request is valid but clashes with the current state (duplicate, full event, ...).
 */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}

}
