package com.ok4ib.paride.mapper;

import java.util.Objects;

import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.parser.ParsedXml;
import com.ok4ib.paride.parser.atom.AtomFeed;
import com.ok4ib.paride.parser.rss.RssFeed;

public class FeedMappingService {

    private final AtomFeedMapper atomMapper;
    private final RssFeedMapper rssMapper;

    public FeedMappingService() {
        this.atomMapper = new AtomFeedMapper();
        this.rssMapper = new RssFeedMapper();
    }

    public MappedFeed map(ParsedXml parsedXml) {
        Objects.requireNonNull(parsedXml, "parsedXml cannot be null");

        if (parsedXml instanceof AtomFeed atomFeed) {
            return atomMapper.map(atomFeed);
        }

        if (parsedXml instanceof RssFeed rssFeed) {
            return rssMapper.map(rssFeed);
        }

        throw new IllegalArgumentException(
                "Unsupported XML feed type: " + parsedXml.getClass().getName()
        );
    }
}