package com.ok4ib.paride.parser.atom;

import java.util.List;

public record AtomEntry(
        String title,
        List<AtomLink> links,
        String published,
        String updated,
        String summary,
        String content,
        String contentSrc
) {
    public AtomEntry {
        links = List.copyOf(links);
    }
}
