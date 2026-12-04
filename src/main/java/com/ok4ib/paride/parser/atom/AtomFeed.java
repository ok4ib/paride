package com.ok4ib.paride.parser.atom;

import java.util.List;

import com.ok4ib.paride.parser.ParsedXml;

public record AtomFeed(
        String title,
        List<AtomLink> links,
        List<AtomEntry> entries
) implements ParsedXml{
    public AtomFeed {
        links = List.copyOf(links);
        entries = List.copyOf(entries);
    }
}
