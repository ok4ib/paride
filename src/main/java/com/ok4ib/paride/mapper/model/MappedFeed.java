package com.ok4ib.paride.mapper.model;

import java.util.List;
import java.util.Objects;

public record MappedFeed(
        String title,
        String websiteUrl,
        List<MappedEntry> entries
) {
	public MappedFeed {
	    Objects.requireNonNull(entries, "entries cannot be null");
	    entries = List.copyOf(entries);
	}
}