package com.ok4ib.paride.normalizer;

import java.util.List;
import java.util.Objects;

import com.ok4ib.paride.mapper.model.MappedEntry;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.entry.EntryData;
import com.ok4ib.paride.model.entry.EntryDataBuilder;

public class FeedEntryNormalizer {

    private final FeedDateParser dateParser = new FeedDateParser();

    public List<EntryData> normalizeAll(MappedFeed feed) {
        Objects.requireNonNull(feed, "feed cannot be null");
        return normalizeAll(feed.entries());
    }

    public List<EntryData> normalizeAll(List<MappedEntry> entries) {
        Objects.requireNonNull(entries, "entries cannot be null");
        return entries.stream()
                .map(this::normalize)
                .toList();
    }

    public EntryData normalize(MappedEntry entry) {
        Objects.requireNonNull(entry, "entry cannot be null");

        return new EntryDataBuilder()
                .title(entry.title())
                .link(entry.link())
                .summary(entry.summary())
                .content(entry.content())
                .contentSrc(entry.contentSrc())
                .publishedAt(
                        switch (entry.feedFormat()) {
                            case RSS -> dateParser.parseRssDate(entry.published()).orElse(null);
                            case ATOM -> dateParser.parseAtomDate(entry.published()).orElse(null);
                        }
                )
                .build();
    }
}