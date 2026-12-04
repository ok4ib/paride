package com.ok4ib.paride.parser.rss;

public final class RssItemBuilder {

    private String title;
    private String link;
    private String description;
    private String pubDate;
    private String contentEncoded;

    public RssItemBuilder title(String title) {
        this.title = title;
        return this;
    }

    public RssItemBuilder link(String link) {
        this.link = link;
        return this;
    }

    public RssItemBuilder description(String description) {
        this.description = description;
        return this;
    }

    public RssItemBuilder pubDate(String pubDate) {
        this.pubDate = pubDate;
        return this;
    }

    public RssItemBuilder contentEncoded(String contentEncoded) {
        this.contentEncoded = contentEncoded;
        return this;
    }
    
    public RssItem build() {
        return new RssItem(title, link, description, pubDate, contentEncoded);
    }
}
