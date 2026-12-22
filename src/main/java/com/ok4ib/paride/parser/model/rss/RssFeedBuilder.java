package com.ok4ib.paride.parser.model.rss;

import com.ok4ib.paride.parser.exceptions.MalformedFeedException;

public final class RssFeedBuilder {

  private RssChannel channel;

  public RssFeedBuilder channel(RssChannel channel) {
    this.channel = channel;
    return this;
  }

  public RssFeed build() {
    if (channel == null) {
      throw new MalformedFeedException("RSS feed must contain a channel");
    }

    return new RssFeed(channel);
  }
}
