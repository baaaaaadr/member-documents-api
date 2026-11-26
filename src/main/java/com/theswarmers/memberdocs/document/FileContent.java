package com.theswarmers.memberdocs.document;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * A generated file (PDF, PNG) ready to be sent inline.
 */
public record FileContent(String filename, MediaType mediaType, byte[] content) {

	public ResponseEntity<byte[]> toResponse() {
		return ResponseEntity.ok()
			.contentType(this.mediaType)
			.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(this.filename).build().toString())
			.body(this.content);
	}

}
