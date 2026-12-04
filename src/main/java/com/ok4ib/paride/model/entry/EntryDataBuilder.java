package com.ok4ib.paride.model.entry;

import java.time.Instant;

import com.ok4ib.paride.model.WebSourceUri;

public final class EntryDataBuilder {

	private String title;
	private WebSourceUri link;
	private String summary;
	private String content;
	private String contentSrc;
	private Instant publishedAt;

    public EntryDataBuilder title(String title) {
        this.title = title;
        return this;
    }

    public EntryDataBuilder link(String url) {
        if (url == null || url.isBlank()) {
            this.link = null;
            return this;
        }

        this.link = WebSourceUri.parse(url.trim());
        return this;
    }

    public EntryDataBuilder summary(String summary) {
        this.summary = summary;
        return this;
    }
    
    public EntryDataBuilder content(String content) {
        this.content = content;
        return this;
    }
    
    public EntryDataBuilder contentSrc(String contentSrc) {
        this.contentSrc = contentSrc;
        return this;
    }

    public EntryDataBuilder publishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
        return this;
    }

    public EntryData build() {
        return new EntryData(title, link, summary, content, contentSrc, publishedAt);
    }
}
