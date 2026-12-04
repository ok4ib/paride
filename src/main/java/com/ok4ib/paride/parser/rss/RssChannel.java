package com.ok4ib.paride.parser.rss;

import java.util.List;

public record RssChannel(
        String title,
        String link,
        String description,
        List<RssItem> items
) {
    public RssChannel {
        items = List.copyOf(items);
    }
}