package com.ok4ib.paride.parser.rss;

import java.util.Objects;

public final class RssFeedBuilder {

    private RssChannel channel;

    public RssFeedBuilder channel(RssChannel channel) {
        this.channel = channel;
        return this;
    }

    public RssFeed build() {
        return new RssFeed(
            Objects.requireNonNull(channel, "channel cannot be null")
        );
    }
}