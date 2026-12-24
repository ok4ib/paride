package com.ok4ib.paride.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.parser.model.rss.RssChannel;
import com.ok4ib.paride.parser.model.rss.RssChannelBuilder;
import com.ok4ib.paride.parser.model.rss.RssFeed;

public class RssFeedMapperTest {
  @Test
  void shouldMapChannelWebsiteUrl() {
    RssChannel channel =
        new RssChannelBuilder().title("Example Feed").link("https://example.com/").build();

    RssFeed feed = new RssFeed(channel);

    RssFeedMapper mapper = new RssFeedMapper();

    MappedFeed mappedFeed = mapper.map(feed);

    assertEquals("https://example.com/", mappedFeed.websiteUrl());
  }
}
