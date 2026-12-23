package com.ok4ib.paride.parser.handlers;

import java.util.List;
import java.util.Optional;

import org.xml.sax.Attributes;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.parser.ParsingReport;
import com.ok4ib.paride.parser.XmlElementResolver;
import com.ok4ib.paride.parser.model.rss.RssChannelBuilder;
import com.ok4ib.paride.parser.model.rss.RssFeed;
import com.ok4ib.paride.parser.model.rss.RssFeedBuilder;
import com.ok4ib.paride.parser.model.rss.RssItemBuilder;
import com.ok4ib.paride.parser.vocabulary.ContentElement;
import com.ok4ib.paride.parser.vocabulary.RssElement;
import com.ok4ib.paride.parser.vocabulary.XmlElement;

/**
 * SAX handler that parses RSS 2.0 documents into the native RSS model.
 *
 * <p>Recognizes RSS channel and item elements, including their titles, links, descriptions and
 * publication dates. Also supports the {@code content:encoded} extension defined by the RSS Content
 * Module.
 *
 * <p>Elements are identified by their namespace URI and local name, independently of the namespace
 * prefix used in the document. Their semantic roles are determined by their position within the RSS
 * document structure.
 *
 * <p>Supports partial parsing when the XML document is incomplete, allowing successfully parsed
 * channel and item data to be retained.
 */
public final class RssParsingHandler
    extends XmlParsingHandler<RssParsingHandler.RssElementContext, RssFeed> {

  /**
   * Identifies the semantic role of XML elements within an RSS document.
   *
   * <p>Unlike {@link RssElement}, which identifies XML elements by their namespace URI and local
   * name, this enum represents their meaning within the RSS document structure.
   *
   * <p>{@code OTHER} represents elements that are not processed by this handler.
   */
  enum RssElementContext {
    RSS,
    RSS_CHANNEL,
    RSS_CHANNEL_TITLE,
    RSS_CHANNEL_LINK,
    RSS_CHANNEL_TTL,
    RSS_CHANNEL_SKIP_HOURS,
    RSS_CHANNEL_SKIP_DAYS,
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
  private final XmlElementResolver elementResolver = new XmlElementResolver();

  @Override
  protected void onElementStart(
      String uri,
      String localName,
      String qName,
      RssElementContext element,
      RssElementContext parent,
      Attributes attributes) {

    switch (element) {
      case RSS -> this.feedBuilder = new RssFeedBuilder();
      case RSS_CHANNEL -> this.channelBuilder = new RssChannelBuilder();
      case RSS_CHANNEL_ITEM -> this.itemBuilder = new RssItemBuilder();

      default -> {}
    }
  }

  @Override
  protected RssElementContext resolveElement(
      String uri, String localName, RssElementContext parent) {

    Optional<XmlElement> resolved = elementResolver.resolve(uri, localName);

    if (resolved.isEmpty()) {
      return RssElementContext.OTHER;
    }

    XmlElement element = resolved.get();

    if (element instanceof RssElement rssElement) {
      return resolveRssElement(rssElement, parent);
    }

    if (element instanceof ContentElement contentElement) {
      return resolveContentElement(contentElement, parent);
    }

    return RssElementContext.OTHER;
  }

  private RssElementContext resolveRssElement(RssElement element, RssElementContext parent) {

    return switch (element) {
      case RSS -> parent == null ? RssElementContext.RSS : RssElementContext.OTHER;

      case CHANNEL ->
          parent == RssElementContext.RSS ? RssElementContext.RSS_CHANNEL : RssElementContext.OTHER;

      case ITEM ->
          parent == RssElementContext.RSS_CHANNEL
              ? RssElementContext.RSS_CHANNEL_ITEM
              : RssElementContext.OTHER;

      case TITLE -> resolveTitle(parent);

      case LINK -> resolveLink(parent);

      case PUB_DATE ->
          parent == RssElementContext.RSS_CHANNEL_ITEM
              ? RssElementContext.RSS_CHANNEL_ITEM_PUBDATE
              : RssElementContext.OTHER;

      case DESCRIPTION ->
          parent == RssElementContext.RSS_CHANNEL_ITEM
              ? RssElementContext.RSS_CHANNEL_ITEM_DESCRIPTION
              : RssElementContext.OTHER;
      case TTL ->
          parent == RssElementContext.RSS_CHANNEL
              ? RssElementContext.RSS_CHANNEL_TTL
              : RssElementContext.OTHER;

      case SKIP_HOURS ->
          parent == RssElementContext.RSS_CHANNEL
              ? RssElementContext.RSS_CHANNEL_SKIP_HOURS
              : RssElementContext.OTHER;

      case SKIP_DAYS ->
          parent == RssElementContext.RSS_CHANNEL
              ? RssElementContext.RSS_CHANNEL_SKIP_DAYS
              : RssElementContext.OTHER;
    };
  }

  private RssElementContext resolveContentElement(
      ContentElement element, RssElementContext parent) {

    return switch (element) {
      case ENCODED ->
          parent == RssElementContext.RSS_CHANNEL_ITEM
              ? RssElementContext.RSS_CHANNEL_ITEM_CONTENT_ENCODED
              : RssElementContext.OTHER;
    };
  }

  private RssElementContext resolveTitle(RssElementContext parent) {
    if (parent == null) {
      return RssElementContext.OTHER;
    }

    return switch (parent) {
      case RSS_CHANNEL -> RssElementContext.RSS_CHANNEL_TITLE;
      case RSS_CHANNEL_ITEM -> RssElementContext.RSS_CHANNEL_ITEM_TITLE;
      default -> RssElementContext.OTHER;
    };
  }

  private RssElementContext resolveLink(RssElementContext parent) {
    if (parent == null) {
      return RssElementContext.OTHER;
    }

    return switch (parent) {
      case RSS_CHANNEL -> RssElementContext.RSS_CHANNEL_LINK;
      case RSS_CHANNEL_ITEM -> RssElementContext.RSS_CHANNEL_ITEM_LINK;
      default -> RssElementContext.OTHER;
    };
  }

  @Override
  protected void processClosingElement(
      RssElementContext element, RssElementContext parent, String value) {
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
