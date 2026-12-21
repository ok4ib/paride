package com.ok4ib.paride.parser.model.rss;

import java.util.ArrayList;
import java.util.List;

public final class RssChannelBuilder {

  private String title;
  private String link;

  private final List<RssItem> items = new ArrayList<>();

  public RssChannelBuilder title(String title) {
    this.title = title;
    return this;
  }

  public RssChannelBuilder link(String link) {
    this.link = link;
    return this;
  }

  public RssChannelBuilder addItem(RssItem item) {
    items.add(item);
    return this;
  }

  public RssChannel build() {
    return new RssChannel(title, link, items);
  }
}
