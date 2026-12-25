package com.ok4ib.paride.parser.handlers;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

import org.xml.sax.Attributes;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.parser.ParsingReport;
import com.ok4ib.paride.parser.XmlElementResolver;
import com.ok4ib.paride.parser.model.rss.RssChannelBuilder;
import com.ok4ib.paride.parser.model.rss.RssFeed;
import com.ok4ib.paride.parser.model.rss.RssFeedBuilder;
import com.ok4ib.paride.parser.model.rss.RssItemBuilder;
import com.ok4ib.paride.parser.vocabulary.ContentElement;
import com.ok4ib.paride.parser.vocabulary.DublinCoreElement;
import com.ok4ib.paride.parser.vocabulary.DublinCoreTermsElement;
import com.ok4ib.paride.parser.vocabulary.GooglePlayElement;
import com.ok4ib.paride.parser.vocabulary.ITunesElement;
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
    extends XmlParsingHandler<RssParsingHandler.ElementContext, RssFeed> {

  private enum Scope {
    ROOT,
    CHANNEL,
    ITEM,
    OTHER
  }

  public record ElementContext(Scope scope, XmlElement element) {
    public static final ElementContext OTHER = new ElementContext(Scope.OTHER, null);
  }

  private static final Map<XmlElement, BiConsumer<RssChannelBuilder, String>> CHANNEL_APPLIERS =
      Map.ofEntries(
          Map.entry(RssElement.TITLE, RssChannelBuilder::title),
          Map.entry(RssElement.LINK, RssChannelBuilder::link),
          Map.entry(RssElement.TTL, RssChannelBuilder::ttl),
          Map.entry(RssElement.SKIP_HOURS, RssChannelBuilder::skipHours),
          Map.entry(RssElement.SKIP_DAYS, RssChannelBuilder::skipDays),
          Map.entry(DublinCoreElement.DESCRIPTION, RssChannelBuilder::dublinCoreDescription),
          Map.entry(DublinCoreElement.DATE, RssChannelBuilder::dublinCoreDate),
          Map.entry(DublinCoreTermsElement.ABSTRACT, RssChannelBuilder::dublinCoreTermsAbstract),
          Map.entry(DublinCoreTermsElement.CREATED, RssChannelBuilder::dublinCoreTermsCreated),
          Map.entry(DublinCoreTermsElement.ISSUED, RssChannelBuilder::dublinCoreTermsIssued),
          Map.entry(DublinCoreTermsElement.VALID, RssChannelBuilder::dublinCoreTermsValid),
          Map.entry(GooglePlayElement.DESCRIPTION, RssChannelBuilder::googlePlayDescription),
          Map.entry(GooglePlayElement.NEW_FEED_URL, RssChannelBuilder::googlePlayNewFeedUrl),
          Map.entry(ITunesElement.TITLE, RssChannelBuilder::iTunesTitle),
          Map.entry(ITunesElement.SUMMARY, RssChannelBuilder::iTunesSummary),
          Map.entry(ITunesElement.NEW_FEED_URL, RssChannelBuilder::iTunesNewFeedUrl));

  private static final Map<XmlElement, BiConsumer<RssItemBuilder, String>> ITEM_APPLIERS =
      Map.ofEntries(
          Map.entry(RssElement.TITLE, RssItemBuilder::title),
          Map.entry(RssElement.PUB_DATE, RssItemBuilder::pubDate),
          Map.entry(RssElement.LINK, RssItemBuilder::link),
          Map.entry(RssElement.DESCRIPTION, RssItemBuilder::description),
          Map.entry(ContentElement.ENCODED, RssItemBuilder::contentEncoded),
          Map.entry(DublinCoreElement.DESCRIPTION, RssItemBuilder::dublinCoreDescription),
          Map.entry(DublinCoreElement.DATE, RssItemBuilder::dublinCoreDate),
          Map.entry(DublinCoreTermsElement.ABSTRACT, RssItemBuilder::dublinCoreTermsAbstract),
          Map.entry(DublinCoreTermsElement.CREATED, RssItemBuilder::dublinCoreTermsCreated),
          Map.entry(DublinCoreTermsElement.ISSUED, RssItemBuilder::dublinCoreTermsIssued),
          Map.entry(DublinCoreTermsElement.VALID, RssItemBuilder::dublinCoreTermsValid),
          Map.entry(GooglePlayElement.DESCRIPTION, RssItemBuilder::googlePlayDescription),
          Map.entry(ITunesElement.TITLE, RssItemBuilder::iTunesTitle),
          Map.entry(ITunesElement.SUMMARY, RssItemBuilder::iTunesSummary),
          Map.entry(ITunesElement.DURATION, RssItemBuilder::iTunesDuration));

  private RssFeedBuilder feedBuilder;
  private RssChannelBuilder channelBuilder;
  private RssItemBuilder itemBuilder;
  private RssFeed parsedFeed;
  private boolean incompleteDocument = true;
  private final XmlElementResolver elementResolver = new XmlElementResolver();

  @Override
  protected void onElementStart(
      String uri,
      String localName,
      String qName,
      ElementContext element,
      ElementContext parent,
      Attributes attributes) {
    if (element == null) {
      return;
    }
    switch (element.scope()) {
      case ROOT -> this.feedBuilder = new RssFeedBuilder();
      case CHANNEL -> {
        if (element.element() == RssElement.CHANNEL) {
          this.channelBuilder = new RssChannelBuilder();
        }
      }
      case ITEM -> {
        if (element.element() == RssElement.ITEM) {
          this.itemBuilder = new RssItemBuilder();
        }
      }
      default -> {}
    }
  }

  @Override
  protected ElementContext resolveElement(String uri, String localName, ElementContext parent) {
    XmlElement element = elementResolver.resolve(uri, localName).orElse(null);
    if (element == null) {
      return ElementContext.OTHER;
    }

    if (element == RssElement.RSS) {
      return parent == null ? new ElementContext(Scope.ROOT, element) : ElementContext.OTHER;
    }
    if (element == RssElement.CHANNEL) {
      return parent != null && parent.scope() == Scope.ROOT
          ? new ElementContext(Scope.CHANNEL, element)
          : ElementContext.OTHER;
    }
    if (element == RssElement.ITEM) {
      return parent != null && parent.scope() == Scope.CHANNEL
          ? new ElementContext(Scope.ITEM, element)
          : ElementContext.OTHER;
    }

    Scope parentScope = parent == null ? Scope.OTHER : parent.scope();
    if (parentScope == Scope.CHANNEL && CHANNEL_APPLIERS.containsKey(element)) {
      return new ElementContext(Scope.CHANNEL, element);
    }
    if (parentScope == Scope.ITEM && ITEM_APPLIERS.containsKey(element)) {
      return new ElementContext(Scope.ITEM, element);
    }
    return ElementContext.OTHER;
  }

  @Override
  protected void processClosingElement(
      ElementContext element, ElementContext parent, String value) {
    if (element == null) {
      return;
    }

    if (element.element() == RssElement.ITEM && element.scope() == Scope.ITEM) {
      if (channelBuilder != null && itemBuilder != null) {
        channelBuilder.addItem(itemBuilder.build());
      }
      itemBuilder = null;
      return;
    }

    if (element.element() == RssElement.CHANNEL && element.scope() == Scope.CHANNEL) {
      if (feedBuilder != null && channelBuilder != null) {
        feedBuilder.channel(channelBuilder.build());
      }
      channelBuilder = null;
      return;
    }

    if (element.scope() == Scope.ROOT) {
      this.incompleteDocument = false;
      return;
    }

    applyValue(element.scope(), element.element(), value);
  }

  private <B> void applyIfPresent(
      Map<XmlElement, BiConsumer<B, String>> appliers,
      B builder,
      XmlElement element,
      String value) {
    if (builder == null || element == null) {
      return;
    }

    BiConsumer<B, String> applier = appliers.get(element);
    if (applier != null) {
      applier.accept(builder, value);
    }
  }

  private void applyValue(Scope scope, XmlElement element, String value) {
    switch (scope) {
      case CHANNEL -> applyIfPresent(CHANNEL_APPLIERS, channelBuilder, element, value);
      case ITEM -> applyIfPresent(ITEM_APPLIERS, itemBuilder, element, value);
      default -> {}
    }
  }

  @Override
  public Optional<RssFeed> getParsedData() {
    if (parsedFeed != null) {
      return Optional.of(parsedFeed);
    }
    if (feedBuilder == null) {
      return Optional.empty();
    }

    if (channelBuilder != null) {
      feedBuilder.channel(channelBuilder.build());
    }

    parsedFeed = feedBuilder.build();
    return Optional.of(parsedFeed);
  }

  @Override
  public ParsingReport getReport() {
    int entryCount =
        getParsedData()
            .map(feed -> feed.channel() != null ? feed.channel().items().size() : 0)
            .orElse(0);

    return new ParsingReport(ParsingMethod.RSS, incompleteDocument, entryCount, List.of());
  }
}
