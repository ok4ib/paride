package com.ok4ib.paride.parser.atom;

import java.util.ArrayList;
import java.util.List;

public final class AtomEntryBuilder {

    private String title;
    private String published;
    private String updated;
    private String summary;
    private String content;
    private String contentSrc;

    private final List<AtomLink> links = new ArrayList<>();

    public AtomEntryBuilder title(String title) {
        this.title = title;
        return this;
    }

    public AtomEntryBuilder published(String published) {
        this.published = published;
        return this;
    }

    public AtomEntryBuilder updated(String updated) {
        this.updated = updated;
        return this;
    }
    
    public AtomEntryBuilder summary(String summary) {
        this.summary = summary;
        return this;
    }

    public AtomEntryBuilder addLink(AtomLink link) {
        links.add(link);
        return this;
    }

    public AtomEntryBuilder content(String content) {
        this.content = content;
        return this;
    }
    
    public AtomEntryBuilder contentSrc(String contentSrc) {
        this.contentSrc = contentSrc;
        return this;
    }
    
    public AtomEntry build() {
        return new AtomEntry(title, links, published, updated, summary, content, contentSrc);
    }
}
