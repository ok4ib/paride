package com.ok4ib.paride.normalizer;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

public class FeedDateParser {
	public Optional<Instant> parseRssDate(String value) {
	    if (value == null || value.isBlank()) {
	        return Optional.empty();
	    }

	    try {
	        return Optional.of(
	                ZonedDateTime.parse(
	                        value.strip(),
	                        DateTimeFormatter.RFC_1123_DATE_TIME
	                ).toInstant()
	        );
	    } catch (DateTimeParseException e) {
	        return Optional.empty();
	    }
	}
	
	public Optional<Instant> parseAtomDate(String value) {
	    if (value == null || value.isBlank()) {
	        return Optional.empty();
	    }

	    try {
	        return Optional.of(
	                OffsetDateTime.parse(
	                        value.strip(),
	                        DateTimeFormatter.ISO_OFFSET_DATE_TIME
	                ).toInstant()
	        );
	    } catch (DateTimeParseException e) {
	        return Optional.empty();
	    }
	}
}
