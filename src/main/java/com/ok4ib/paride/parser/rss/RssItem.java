package com.ok4ib.paride.parser.rss;

public record RssItem(
        String title,
        String link,
        String description,
        String pubDate,
        String contentEncoded
) {}