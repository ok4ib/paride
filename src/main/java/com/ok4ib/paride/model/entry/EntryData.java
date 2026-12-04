package com.ok4ib.paride.model.entry;

import java.time.Instant;

import com.ok4ib.paride.model.WebSourceUri;

public record EntryData(
        String title,
        WebSourceUri link,
        String summary,
        String content,
        String contentSrc,
        Instant publishedAt
) {
	
	public EntryData {
	    if (title == null && link == null
	            && summary == null && content == null) {
	        throw new IllegalArgumentException(
	            "An entry must contain at least one meaningful field"
	        );
	    }
	}
}