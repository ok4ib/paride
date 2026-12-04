package com.ok4ib.paride.mapper;

import java.util.List;

import com.ok4ib.paride.mapper.model.MappedEntry;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.FeedFormat;
import com.ok4ib.paride.parser.atom.AtomFeed;
import com.ok4ib.paride.parser.atom.AtomLink;

public class AtomFeedMapper implements FeedMapper<AtomFeed> {

    @Override
    public MappedFeed map(AtomFeed feed) {
        String websiteUrl = feed.links().stream()
                .filter(link -> link.rel() == null
                        || link.rel().equals("alternate"))
                .map(AtomLink::href)
                .findFirst()
                .orElse(null);

        List<MappedEntry> entries = feed.entries().stream()
                .map(entry -> new MappedEntry(
                        FeedFormat.ATOM,
                        entry.title(),
                        entry.links().stream()
                                .filter(link -> link.rel() == null
                                        || link.rel().equals("alternate"))
                                .map(AtomLink::href)
                                .findFirst()
                                .orElse(null),
                        entry.summary(),
                        entry.content(),
                        entry.contentSrc(),
                        entry.published()
                ))
                .toList();

        return new MappedFeed(feed.title(), websiteUrl, entries);
    }
}