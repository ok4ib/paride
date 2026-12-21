package com.ok4ib.paride.parser;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.xml.sax.helpers.AttributesImpl;

import com.ok4ib.paride.parser.handlers.RssParsingHandler;
import com.ok4ib.paride.parser.model.rss.RssFeed;

class RssParsingHandlerTest {

  @Test
  void parsesStandardRssFeed() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    element(handler, "title", "Example feed");
    element(handler, "link", "https://example.com");
    element(handler, "description", "Example description");

    start(handler, "item");

    element(handler, "title", "First article");
    element(handler, "link", "https://example.com/first");
    element(handler, "description", "First description");
    element(handler, "pubDate", "Mon, 21 Dec 2026 10:00:00 GMT");

    end(handler, "item");

    start(handler, "item");

    element(handler, "title", "Second article");
    element(handler, "link", "https://example.com/second");
    element(handler, "description", "Second description");
    element(handler, "pubDate", "Mon, 21 Dec 2026 11:00:00 GMT");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("Example feed", feed.channel().title());
    assertEquals("https://example.com", feed.channel().link());

    assertEquals(2, feed.channel().items().size());

    var first = feed.channel().items().get(0);

    assertEquals("First article", first.title());
    assertEquals("https://example.com/first", first.link());
    assertEquals("First description", first.description());
    assertEquals("Mon, 21 Dec 2026 10:00:00 GMT", first.pubDate());

    var second = feed.channel().items().get(1);

    assertEquals("Second article", second.title());
    assertEquals("https://example.com/second", second.link());
    assertEquals("Second description", second.description());
    assertEquals("Mon, 21 Dec 2026 11:00:00 GMT", second.pubDate());
  }

  @Test
  void ignoresEncodedElementFromUnknownNamespace() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    handler.startElement(
        "https://example.com/unknown", "encoded", "content:encoded", new AttributesImpl());

    String content = "<p>Hello world</p>";
    handler.characters(content.toCharArray(), 0, content.length());

    handler.endElement("https://example.com/unknown", "encoded", "content:encoded");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    var feed = handler.getParsedData().orElseThrow();

    assertNull(feed.channel().items().get(0).contentEncoded());
  }

  @Test
  void ignoresContentEncodedElementFromUnknownNamespace() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    handler.startElement(
        "https://example.com/unknown", "encoded", "content:encoded", new AttributesImpl());

    String content = "<p>Hello world</p>";
    handler.characters(content.toCharArray(), 0, content.length());

    handler.endElement("https://example.com/unknown", "encoded", "content:encoded");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    var feed = handler.getParsedData().orElseThrow();

    assertNull(feed.channel().items().get(0).contentEncoded());
  }

  @Test
  void ignoresContentEncodedElementWithoutNamespace() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    element(handler, "encoded", "<p>Hello world</p>");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    var feed = handler.getParsedData().orElseThrow();

    assertNull(feed.channel().items().get(0).contentEncoded());
  }

  @Test
  void parsesContentEncodedElement() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    handler.startElement(
        "http://purl.org/rss/1.0/modules/content/", "encoded", "c:encoded", new AttributesImpl());

    String content = "<p>Hello world</p>";
    handler.characters(content.toCharArray(), 0, content.length());

    handler.endElement("http://purl.org/rss/1.0/modules/content/", "encoded", "c:encoded");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    var feed = handler.getParsedData().orElseThrow();

    assertEquals(content, feed.channel().items().get(0).contentEncoded());
  }

  private static void start(RssParsingHandler handler, String name) throws Exception {
    handler.startElement("", name, name, new AttributesImpl());
  }

  private static void end(RssParsingHandler handler, String name) throws Exception {
    handler.endElement("", name, name);
  }

  private static void element(RssParsingHandler handler, String name, String value)
      throws Exception {
    start(handler, name);
    handler.characters(value.toCharArray(), 0, value.length());
    end(handler, name);
  }
}
