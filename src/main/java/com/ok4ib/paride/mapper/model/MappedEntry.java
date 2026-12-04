package com.ok4ib.paride.mapper.model;

import java.util.Objects;

import com.ok4ib.paride.model.FeedFormat;

public record MappedEntry(
		FeedFormat feedFormat,
        String title,
        String link,
        String summary,
        String content,
        String contentSrc,
        String published
) {
	
	public MappedEntry {
	    Objects.requireNonNull(feedFormat, "feedFormat cannot be null");
	}
}
