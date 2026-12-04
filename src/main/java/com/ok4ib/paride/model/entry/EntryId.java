package com.ok4ib.paride.model.entry;

public record EntryId(
		long value
) {
	public EntryId {
	    if (value <= 0) {
	        throw new IllegalArgumentException(
	            "EntryId must be positive"
	        );
	    }
	}
}
