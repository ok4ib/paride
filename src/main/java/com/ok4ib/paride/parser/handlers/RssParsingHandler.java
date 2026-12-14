package com.ok4ib.paride.parser.handlers;

import java.util.List;
import java.util.Optional;

import org.xml.sax.Attributes;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.model.parsing.ParsingReport;
import com.ok4ib.paride.parser.rss.RssChannelBuilder;
import com.ok4ib.paride.parser.rss.RssFeed;
import com.ok4ib.paride.parser.rss.RssFeedBuilder;
import com.ok4ib.paride.parser.rss.RssItemBuilder;

/**
 * SAX handler that parses RSS 2.0 documents into the native RSS model.
 *
 * <p>Recognizes RSS channel and item elements, including their titles, links, descriptions and
 * publication dates. Also supports the {@code content:encoded} extension defined by the RSS Content
 * Module.
 *
 * <p>Elements are identified using their local names, namespace URIs and parent elements to
 * distinguish RSS elements from extensions that may use the same local names.
 *
 * <p>Supports partial parsing when the XML document is incomplete, allowing successfully parsed
 * channel and item data to be retained.
 */
public final class RssParsingHandler
    extends XmlParsingHandler<RssParsingHandler.RssElement, RssFeed> {
  private static final String CONTENT_NAMESPACE = "http://purl.org/rss/1.0/modules/content/";

  /**
   * Identifies the RSS elements recognized by this handler.
   *
   * <p>Each constant represents a specific element in the RSS document structure. {@code OTHER}
   * identifies elements that are not handled
   */
  enum RssElement {
    RSS,
    RSS_CHANNEL,
    RSS_CHANNEL_TITLE,
    RSS_CHANNEL_LINK,
    RSS_CHANNEL_ITEM,
    RSS_CHANNEL_ITEM_TITLE,
    RSS_CHANNEL_ITEM_LINK,
    RSS_CHANNEL_ITEM_PUBDATE,
    RSS_CHANNEL_ITEM_DESCRIPTION,
    RSS_CHANNEL_ITEM_CONTENT_ENCODED,
    OTHER
  }

  private RssFeedBuilder feedBuilder;
  private RssChannelBuilder channelBuilder;
  private RssItemBuilder itemBuilder;
  private boolean incompleteDocument = true;

  @Override
  protected void onElementStart(
      String uri,
      String localName,
      String qName,
      RssElement element,
      RssElement parent,
      Attributes attributes) {

    switch (element) {
      case RSS -> this.feedBuilder = new RssFeedBuilder();
      case RSS_CHANNEL -> this.channelBuilder = new RssChannelBuilder();
      case RSS_CHANNEL_ITEM -> this.itemBuilder = new RssItemBuilder();

      default -> {}
    }
  }

  @Override
  protected RssElement resolveElement(String uri, String localName, RssElement parent) {

    return switch (localName) {
      case "rss" -> parent == null ? RssElement.RSS : RssElement.OTHER;

      case "channel" -> parent == RssElement.RSS ? RssElement.RSS_CHANNEL : RssElement.OTHER;

      case "item" ->
          parent == RssElement.RSS_CHANNEL ? RssElement.RSS_CHANNEL_ITEM : RssElement.OTHER;

      case "title" ->
          switch (parent) {
            case RSS_CHANNEL -> RssElement.RSS_CHANNEL_TITLE;
            case RSS_CHANNEL_ITEM -> RssElement.RSS_CHANNEL_ITEM_TITLE;
            default -> RssElement.OTHER;
          };

      case "link" -> {
        if (!uri.isEmpty()) {
          yield RssElement.OTHER;
        }

        yield switch (parent) {
          case RSS_CHANNEL -> RssElement.RSS_CHANNEL_LINK;
          case RSS_CHANNEL_ITEM -> RssElement.RSS_CHANNEL_ITEM_LINK;
          default -> RssElement.OTHER;
        };
      }

      case "encoded" ->
          CONTENT_NAMESPACE.equals(uri) && parent == RssElement.RSS_CHANNEL_ITEM
              ? RssElement.RSS_CHANNEL_ITEM_CONTENT_ENCODED
              : RssElement.OTHER;
      case "description" ->
          parent == RssElement.RSS_CHANNEL_ITEM
              ? RssElement.RSS_CHANNEL_ITEM_DESCRIPTION
              : RssElement.OTHER;

      case "pubDate" ->
          parent == RssElement.RSS_CHANNEL_ITEM
              ? RssElement.RSS_CHANNEL_ITEM_PUBDATE
              : RssElement.OTHER;

      default -> RssElement.OTHER;
    };
  }

  @Override
  protected void processClosingElement(RssElement element, RssElement parent, String value) {
    switch (element) {
      case RSS_CHANNEL_TITLE -> {
        if (channelBuilder != null) {
          channelBuilder.title(value);
        }
      }
      case RSS_CHANNEL_LINK -> {
        if (channelBuilder != null) {
          channelBuilder.link(value);
        }
      }

      case RSS_CHANNEL_ITEM -> {
        if (channelBuilder != null && itemBuilder != null) {
          channelBuilder.addItem(itemBuilder.build());
        }
        itemBuilder = null;
      }

      case RSS_CHANNEL_ITEM_TITLE -> {
        if (itemBuilder != null) {
          itemBuilder.title(value);
        }
      }
      case RSS_CHANNEL_ITEM_PUBDATE -> {
        if (itemBuilder != null) {
          itemBuilder.pubDate(value);
        }
      }
      case RSS_CHANNEL_ITEM_LINK -> {
        if (itemBuilder != null) {
          itemBuilder.link(value);
        }
      }
      case RSS_CHANNEL_ITEM_DESCRIPTION -> {
        if (itemBuilder != null) {
          itemBuilder.description(value);
        }
      }

      case RSS_CHANNEL_ITEM_CONTENT_ENCODED -> {
        if (itemBuilder != null) {
          itemBuilder.contentEncoded(value);
        }
      }

      case RSS_CHANNEL -> {
        if (feedBuilder != null && channelBuilder != null) {
          feedBuilder.channel(channelBuilder.build());
        }
        channelBuilder = null;
      }
      case RSS -> {
        this.incompleteDocument = false;
      }
      default -> {}
    }
  }

  @Override
  public Optional<RssFeed> getParsedData() {
    if (feedBuilder == null) {
      return Optional.empty();
    }

    if (channelBuilder != null) {
      feedBuilder.channel(channelBuilder.build());
    }

    return Optional.of(feedBuilder.build());
  }

  @Override
  public ParsingReport getReport() {
    int entryCount = getParsedData().map(feed -> feed.channel().items().size()).orElse(0);

    return new ParsingReport(ParsingMethod.RSS, incompleteDocument, entryCount, List.of());
  }
}
