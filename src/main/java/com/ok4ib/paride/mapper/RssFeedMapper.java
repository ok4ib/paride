package com.ok4ib.paride.mapper;

import java.util.List;

import com.ok4ib.paride.mapper.model.MappedEntry;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.FeedFormat;
import com.ok4ib.paride.parser.rss.RssFeed;

public class RssFeedMapper implements FeedMapper<RssFeed> {

    @Override
    public MappedFeed map(RssFeed feed) {
        List<MappedEntry> entries = feed.channel().items().stream()
                .map(item -> new MappedEntry(
                        FeedFormat.RSS,
                        item.title(),
                        item.link(),
                        item.description(),
                        item.contentEncoded(),
                        null,
                        item.pubDate()
                ))
                .toList();

        return new MappedFeed(
                feed.channel().title(),
                feed.channel().link(),
                entries
        );
    }
}