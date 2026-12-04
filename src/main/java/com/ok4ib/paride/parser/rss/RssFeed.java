package com.ok4ib.paride.parser.rss;

import java.util.Objects;

import com.ok4ib.paride.parser.ParsedXml;

public record RssFeed(RssChannel channel) implements ParsedXml{

    public RssFeed {
        Objects.requireNonNull(channel, "channel cannot be null");
    }
}