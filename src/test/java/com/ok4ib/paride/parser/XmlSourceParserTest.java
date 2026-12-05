package com.ok4ib.paride.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.ok4ib.paride.parser.rss.RssFeed;

class XmlSourceParserTest {

    @Test
    void shouldParseRssChannelWebsiteUrl() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0">
                    <channel>
                        <title>Example Feed</title>
                        <link>https://example.com/</link>
                        <description>Example description</description>
                    </channel>
                </rss>
                """;

        ByteArrayInputStream input = new ByteArrayInputStream(
                xml.getBytes(StandardCharsets.UTF_8)
        );

        XmlSourceParser parser = new XmlSourceParser();

        var attempt = parser.parse(input);

        RssFeed feed = assertInstanceOf(
                RssFeed.class,
                attempt.parsedXml()
        );

        assertEquals(
                "https://example.com/",
                feed.channel().link()
        );
    }
}
