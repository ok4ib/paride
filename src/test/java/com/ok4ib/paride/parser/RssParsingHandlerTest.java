package com.ok4ib.paride.parser;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.xml.sax.helpers.AttributesImpl;

import com.ok4ib.paride.parser.exceptions.MalformedFeedException;
import com.ok4ib.paride.parser.rss.RssParsingHandler;
import com.ok4ib.paride.parser.rss.model.RssChannel;
import com.ok4ib.paride.parser.rss.model.RssFeed;
import com.ok4ib.paride.parser.rss.model.RssItem;
import com.ok4ib.paride.parser.xml.vocabulary.KnownNamespaces;

class RssParsingHandlerTest {

  /*
   *  healthy cases
   */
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
  void parsesContentEncodedWithAlternativePrefix() throws Exception {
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

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals(content, feed.channel().items().get(0).contentEncoded());
  }

  @Test
  void parsesContentEncodedWithStandardPrefix() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    String namespaceUri = KnownNamespaces.CONTENT;
    String content = "<p>Hello world</p>";

    handler.startElement(namespaceUri, "encoded", "content:encoded", new AttributesImpl());
    handler.characters(content.toCharArray(), 0, content.length());
    handler.endElement(namespaceUri, "encoded", "content:encoded");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals(content, feed.channel().items().get(0).contentEncoded());
  }

  @Test
  void preservesTextFromNestedElements() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    start(handler, "description");

    String firstPart = "Hello ";
    handler.characters(firstPart.toCharArray(), 0, firstPart.length());

    start(handler, "b");

    String nestedPart = "beautiful";
    handler.characters(nestedPart.toCharArray(), 0, nestedPart.length());

    end(handler, "b");

    String lastPart = " world";
    handler.characters(lastPart.toCharArray(), 0, lastPart.length());

    end(handler, "description");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("Hello beautiful world", feed.channel().items().get(0).description());
  }

  @Test
  void preservesUnfinishedItemWhenBuildingPartialFeed() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    element(handler, "title", "Unfinished article");
    element(handler, "link", "https://example.com/article");

    // The item, channel and RSS document are still open.
    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals(1, feed.channel().items().size());

    RssItem item = feed.channel().items().getFirst();

    assertEquals("Unfinished article", item.title());
    assertEquals("https://example.com/article", item.link());
  }

  @Test
  void preservesCompletedAndUnfinishedItemsWhenBuildingPartialFeed() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    start(handler, "item");
    element(handler, "title", "First article");
    end(handler, "item");

    start(handler, "item");
    element(handler, "title", "Second article");

    // The second item is still open.
    RssFeed feed = handler.getParsedData().orElseThrow();

    List<RssItem> items = feed.channel().items();

    assertEquals(2, items.size());
    assertEquals("First article", items.get(0).title());
    assertEquals("Second article", items.get(1).title());
  }

  @Test
  void parsesTextSplitAcrossMultipleCharacterCallbacks() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    start(handler, "title");

    String firstPart = "First ";
    String secondPart = "article";

    handler.characters(firstPart.toCharArray(), 0, firstPart.length());
    handler.characters(secondPart.toCharArray(), 0, secondPart.length());

    end(handler, "title");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("First article", feed.channel().items().get(0).title());
  }

  @Test
  void parsesFeedWithoutItems() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    element(handler, "title", "Test feed");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();
    RssChannel channel = feed.channel();
    assertEquals("Test feed", channel.title());
    assertTrue(channel.items().isEmpty());
  }

  @Test
  void parsesItemWithoutLink() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    element(handler, "title", "Example article");
    element(handler, "description", "Example description");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();
    RssItem item = feed.channel().items().get(0);

    assertEquals("Example article", item.title());
    assertNull(item.link());
    assertEquals("Example description", item.description());
  }

  /*
   *  ignores foreigner elements
   */
  @Test
  void ignoresUnknownElements() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    element(handler, "title", "Example feed");
    element(handler, "unknown", "Unknown channel element");

    start(handler, "item");

    element(handler, "title", "Example article");
    element(handler, "unknown", "Unknown item element");
    element(handler, "link", "https://example.com/article");
    element(handler, "description", "Example description");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("Example feed", feed.channel().title());
    assertEquals(1, feed.channel().items().size());

    RssItem item = feed.channel().items().get(0);

    assertEquals("Example article", item.title());
    assertEquals("https://example.com/article", item.link());
    assertEquals("Example description", item.description());
  }

  @Test
  void ignoresAtomTitleInsideRssItem() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    element(handler, "title", "Example feed");

    start(handler, "item");

    handler.startElement(KnownNamespaces.ATOM, "title", "atom:title", new AttributesImpl());

    String atomTitle = "Atom title";
    handler.characters(atomTitle.toCharArray(), 0, atomTitle.length());

    handler.endElement(KnownNamespaces.ATOM, "title", "atom:title");

    element(handler, "title", "RSS title");
    element(handler, "link", "https://example.com/article");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals(1, feed.channel().items().size());
    assertEquals("RSS title", feed.channel().items().get(0).title());
  }

  @Test
  void ignoresNestedItem() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    start(handler, "item");
    element(handler, "title", "First article");
    element(handler, "link", "https://example.com/first");
    element(handler, "description", "First description");
    element(handler, "pubDate", "Mon, 21 Dec 2026 10:00:00 GMT");

    // nested item
    start(handler, "item");
    element(handler, "title", "Nested article");
    element(handler, "link", "https://example.com/nested");
    element(handler, "description", "Nested description");
    element(handler, "pubDate", "Mon, 21 Dec 2026 11:00:00 GMT");
    end(handler, "item");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    List<RssItem> items = feed.channel().items();
    assertEquals(1, items.size());

    RssItem first = items.get(0);
    assertEquals("First article", first.title());
    assertEquals("https://example.com/first", first.link());
    assertEquals("First description", first.description());
    assertEquals("Mon, 21 Dec 2026 10:00:00 GMT", first.pubDate());
  }

  @Test
  void ignoresNestedTitleInsideChannelDescription() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    element(handler, "title", "Original channel title");

    // <dc:description>
    handler.startElement(
        "http://purl.org/dc/elements/1.1/", "description", "dc:description", new AttributesImpl());

    // <title>Nested title</title>
    element(handler, "title", "Nested title");

    // </dc:description>
    handler.endElement("http://purl.org/dc/elements/1.1/", "description", "dc:description");

    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("Original channel title", feed.channel().title());
  }

  @Test
  void includesTextFromThreeNestedTitles() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");

    start(handler, "title");

    String first = "First ";
    handler.characters(first.toCharArray(), 0, first.length());

    start(handler, "title");

    String second = "Second ";
    handler.characters(second.toCharArray(), 0, second.length());

    element(handler, "title", "Third");

    end(handler, "title");
    end(handler, "title");

    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("First Second Third", feed.channel().title());
  }

  @Test
  void ignoresContentEncodedElementFromUnknownNamespace() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    handler.startElement(
        "https://unknown.com/unknown", "encoded", "content:encoded", new AttributesImpl());

    String content = "<p>Hello world</p>";
    handler.characters(content.toCharArray(), 0, content.length());

    handler.endElement("https://unknown.com/unknown", "encoded", "content:encoded");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    var feed = handler.getParsedData().orElseThrow();

    assertNull(feed.channel().items().get(0).contentEncoded());
  }

  @Test
  void ignoresChannelOutsideRss() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    // Channel outside RSS
    start(handler, "channel");
    element(handler, "title", "Invalid feed");
    element(handler, "link", "https://invalid-feed.com");

    start(handler, "item");
    element(handler, "title", "Invalid article");
    end(handler, "item");

    end(handler, "channel");

    // Valid RSS feed
    start(handler, "rss");
    start(handler, "channel");
    element(handler, "title", "Valid feed");
    element(handler, "link", "https://example.com");

    start(handler, "item");
    element(handler, "title", "Valid article");
    element(handler, "link", "https://example.com/article");
    end(handler, "item");

    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("Valid feed", feed.channel().title());
    assertEquals("https://example.com", feed.channel().link());
    assertEquals(1, feed.channel().items().size());
    assertEquals("Valid article", feed.channel().items().get(0).title());
  }

  @Test
  void ignoresItemOutsideChannel() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");

    // Item outside channel
    start(handler, "item");
    element(handler, "title", "Invalid article");
    element(handler, "link", "https://example.com/invalid");
    end(handler, "item");

    // Valid channel
    start(handler, "channel");
    element(handler, "title", "Valid feed");
    element(handler, "link", "https://example.com");

    start(handler, "item");
    element(handler, "title", "Valid article");
    element(handler, "link", "https://example.com/valid");
    end(handler, "item");

    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();

    assertEquals("Valid feed", feed.channel().title());
    assertEquals("https://example.com", feed.channel().link());
    assertEquals(1, feed.channel().items().size());
    assertEquals("Valid article", feed.channel().items().get(0).title());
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

  /*
   *  broken feeds
   */
  @Test
  void throwsMalformedFeedExceptionWhenChannelIsMissing() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");

    start(handler, "item");
    element(handler, "title", "Orphan article");
    element(handler, "link", "https://example.com/orphan");
    element(handler, "description", "Article without a channel");
    end(handler, "item");

    end(handler, "rss");

    assertThrows(MalformedFeedException.class, handler::getParsedData);
  }

  @Test
  void parsesItemWithoutTitle() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    element(handler, "link", "https://example.com/article");
    element(handler, "description", "Example description");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();
    RssItem item = feed.channel().items().get(0);

    assertNull(item.title());
    assertEquals("https://example.com/article", item.link());
    assertEquals("Example description", item.description());
  }

  @Test
  void parsesItemWithoutDescription() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    element(handler, "title", "Example article");
    element(handler, "link", "https://example.com/article");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();
    RssItem item = feed.channel().items().get(0);

    assertEquals("Example article", item.title());
    assertEquals("https://example.com/article", item.link());
    assertNull(item.description());
  }

  @Test
  void parsesItemWithEmptyFields() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");

    element(handler, "title", "");
    element(handler, "link", "");
    element(handler, "description", "");

    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();
    RssItem item = feed.channel().items().get(0);

    assertEquals("", item.title());
    assertEquals("", item.link());
    assertEquals("", item.description());
  }

  @Test
  void handlesEmptyItem() throws Exception {
    RssParsingHandler handler = new RssParsingHandler();

    start(handler, "rss");
    start(handler, "channel");
    start(handler, "item");
    end(handler, "item");
    end(handler, "channel");
    end(handler, "rss");

    RssFeed feed = handler.getParsedData().orElseThrow();
    List<RssItem> items = feed.channel().items();
    assertEquals(1, items.size());

    RssItem firstItem = items.getFirst();

    assertNull(firstItem.title());
    assertNull(firstItem.link());
    assertNull(firstItem.description());
  }

  /*
   * helpers
   */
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
