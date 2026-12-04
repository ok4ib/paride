package com.ok4ib.paride.parser.atom;

import java.util.ArrayList;
import java.util.List;

public final class AtomFeedBuilder {

    private String title;

    private final List<AtomLink> links = new ArrayList<>();
    private final List<AtomEntry> entries = new ArrayList<>();

    public AtomFeedBuilder title(String title) {
        this.title = title;
        return this;
    }

    public AtomFeedBuilder addLink(AtomLink link) {
        links.add(link);
        return this;
    }

    public AtomFeedBuilder addEntry(AtomEntry entry) {
        entries.add(entry);
        return this;
    }

    public AtomFeed build() {
        return new AtomFeed(title, links, entries);
    }
}
