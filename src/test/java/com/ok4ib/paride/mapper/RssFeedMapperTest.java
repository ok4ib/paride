package com.ok4ib.paride.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.parser.rss.RssChannel;
import com.ok4ib.paride.parser.rss.RssFeed;

public class RssFeedMapperTest {
	@Test
    void shouldMapChannelWebsiteUrl() {
        RssChannel channel = new RssChannel(
                "Example Feed",
                "https://example.com/",
                "Example description",
                List.of()
        );

        RssFeed feed = new RssFeed(channel);

        RssFeedMapper mapper = new RssFeedMapper();

        MappedFeed mappedFeed = mapper.map(feed);

        assertEquals(
                "https://example.com/",
                mappedFeed.websiteUrl()
        );
    }
}
