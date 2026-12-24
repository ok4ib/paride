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
    RSS_CHANNEL_DC_DESCRIPTION,
    RSS_CHANNEL_DC_DATE,
    RSS_CHANNEL_DCTERMS_ABSTRACT,
    RSS_CHANNEL_DCTERMS_CREATED,
    RSS_CHANNEL_DCTERMS_ISSUED,
    RSS_CHANNEL_DCTERMS_VALID,
    RSS_CHANNEL_GOOGLE_PLAY_DESCRIPTION,
    RSS_CHANNEL_GOOGLE_PLAY_NEW_FEED_URL,
    RSS_CHANNEL_ITUNES_TITLE,
    RSS_CHANNEL_ITUNES_SUMMARY,
    RSS_CHANNEL_ITUNES_NEW_FEED_URL,
    RSS_CHANNEL_ITEM,
    RSS_CHANNEL_ITEM_TITLE,
    RSS_CHANNEL_ITEM_LINK,
    RSS_CHANNEL_ITEM_PUBDATE,
    RSS_CHANNEL_ITEM_DESCRIPTION,
    RSS_CHANNEL_ITEM_CONTENT_ENCODED,
    RSS_CHANNEL_ITEM_DC_DESCRIPTION,
    RSS_CHANNEL_ITEM_DC_DATE,
    RSS_CHANNEL_ITEM_DCTERMS_ABSTRACT,
    RSS_CHANNEL_ITEM_DCTERMS_CREATED,
    RSS_CHANNEL_ITEM_DCTERMS_ISSUED,
    RSS_CHANNEL_ITEM_DCTERMS_VALID,
    RSS_CHANNEL_ITEM_GOOGLE_PLAY_DESCRIPTION,
    RSS_CHANNEL_ITEM_ITUNES_TITLE,
    RSS_CHANNEL_ITEM_ITUNES_SUMMARY,
    RSS_CHANNEL_ITEM_ITUNES_DURATION,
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

    if (element instanceof DublinCoreElement dcElement) {
      return resolveDublinCoreElement(dcElement, parent);
    }

    if (element instanceof DublinCoreTermsElement dctermsElement) {
      return resolveDublinCoreTermsElement(dctermsElement, parent);
    }

    if (element instanceof GooglePlayElement gpElement) {
      return resolveGooglePlayElement(gpElement, parent);
    }

    if (element instanceof ITunesElement itunesElement) {
      return resolveItunesElement(itunesElement, parent);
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
          resolveByParent(
              parent, RssElementContext.OTHER, RssElementContext.RSS_CHANNEL_ITEM_PUBDATE);

      case DESCRIPTION ->
          resolveByParent(
              parent, RssElementContext.OTHER, RssElementContext.RSS_CHANNEL_ITEM_DESCRIPTION);

      case TTL ->
          resolveByParent(parent, RssElementContext.RSS_CHANNEL_TTL, RssElementContext.OTHER);

      case SKIP_HOURS ->
          resolveByParent(
              parent, RssElementContext.RSS_CHANNEL_SKIP_HOURS, RssElementContext.OTHER);

      case SKIP_DAYS ->
          resolveByParent(parent, RssElementContext.RSS_CHANNEL_SKIP_DAYS, RssElementContext.OTHER);
    };
  }

  private RssElementContext resolveContentElement(
      ContentElement element, RssElementContext parent) {
    return switch (element) {
      case ENCODED ->
          resolveByParent(
              parent, RssElementContext.OTHER, RssElementContext.RSS_CHANNEL_ITEM_CONTENT_ENCODED);
    };
  }

  private RssElementContext resolveDublinCoreElement(
      DublinCoreElement element, RssElementContext parent) {
    return switch (element) {
      case DESCRIPTION ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_DC_DESCRIPTION,
              RssElementContext.RSS_CHANNEL_ITEM_DC_DESCRIPTION);
      case DATE ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_DC_DATE,
              RssElementContext.RSS_CHANNEL_ITEM_DC_DATE);
    };
  }

  private RssElementContext resolveDublinCoreTermsElement(
      DublinCoreTermsElement element, RssElementContext parent) {

    return switch (element) {
      case ABSTRACT ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_DCTERMS_ABSTRACT,
              RssElementContext.RSS_CHANNEL_ITEM_DCTERMS_ABSTRACT);
      case CREATED ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_DCTERMS_CREATED,
              RssElementContext.RSS_CHANNEL_ITEM_DCTERMS_CREATED);
      case ISSUED ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_DCTERMS_ISSUED,
              RssElementContext.RSS_CHANNEL_ITEM_DCTERMS_ISSUED);
      case VALID ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_DCTERMS_VALID,
              RssElementContext.RSS_CHANNEL_ITEM_DCTERMS_VALID);
    };
  }

  private RssElementContext resolveGooglePlayElement(
      GooglePlayElement element, RssElementContext parent) {
    return switch (element) {
      case DESCRIPTION ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_GOOGLE_PLAY_DESCRIPTION,
              RssElementContext.RSS_CHANNEL_ITEM_GOOGLE_PLAY_DESCRIPTION);
      case NEW_FEED_URL ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_GOOGLE_PLAY_NEW_FEED_URL,
              RssElementContext.OTHER);
    };
  }

  private RssElementContext resolveItunesElement(ITunesElement element, RssElementContext parent) {

    return switch (element) {
      case TITLE ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_ITUNES_TITLE,
              RssElementContext.RSS_CHANNEL_ITEM_ITUNES_TITLE);
      case SUMMARY ->
          resolveByParent(
              parent,
              RssElementContext.RSS_CHANNEL_ITUNES_SUMMARY,
              RssElementContext.RSS_CHANNEL_ITEM_ITUNES_SUMMARY);

      case DURATION ->
          resolveByParent(
              parent, RssElementContext.OTHER, RssElementContext.RSS_CHANNEL_ITEM_ITUNES_DURATION);

      case NEW_FEED_URL ->
          resolveByParent(
              parent, RssElementContext.RSS_CHANNEL_ITUNES_NEW_FEED_URL, RssElementContext.OTHER);
    };
  }

  @Override
  protected void processClosingElement(
      RssElementContext element, RssElementContext parent, String value) {
    switch (element) {
      case RSS_CHANNEL_ITEM -> {
        if (channelBuilder != null && itemBuilder != null) {
          channelBuilder.addItem(itemBuilder.build());
        }
        itemBuilder = null;
      }
      case RSS_CHANNEL -> {
        if (feedBuilder != null && channelBuilder != null) {
          feedBuilder.channel(channelBuilder.build());
        }
        channelBuilder = null;
      }
      case RSS -> this.incompleteDocument = false;
      default -> {
        if (applyToChannel(element, value)) {
          return;
        }
        applyToItem(element, value);
      }
    }
  }

  private boolean applyToChannel(RssElementContext element, String value) {
    if (channelBuilder == null) {
      return false;
    }
    switch (element) {
      case RSS_CHANNEL_TITLE -> channelBuilder.title(value);
      case RSS_CHANNEL_LINK -> channelBuilder.link(value);
      case RSS_CHANNEL_TTL -> channelBuilder.ttl(value);
      case RSS_CHANNEL_SKIP_HOURS -> channelBuilder.skipHours(value);
      case RSS_CHANNEL_SKIP_DAYS -> channelBuilder.skipDays(value);
      case RSS_CHANNEL_DC_DESCRIPTION -> channelBuilder.dublinCoreDescription(value);
      case RSS_CHANNEL_DC_DATE -> channelBuilder.dublinCoreDate(value);
      case RSS_CHANNEL_DCTERMS_ABSTRACT -> channelBuilder.dublinCoreTermsAbstract(value);
      case RSS_CHANNEL_DCTERMS_CREATED -> channelBuilder.dublinCoreTermsCreated(value);
      case RSS_CHANNEL_DCTERMS_ISSUED -> channelBuilder.dublinCoreTermsIssued(value);
      case RSS_CHANNEL_DCTERMS_VALID -> channelBuilder.dublinCoreTermsValid(value);
      case RSS_CHANNEL_GOOGLE_PLAY_DESCRIPTION -> channelBuilder.googlePlayDescription(value);
      case RSS_CHANNEL_GOOGLE_PLAY_NEW_FEED_URL -> channelBuilder.googlePlayNewFeedUrl(value);
      case RSS_CHANNEL_ITUNES_TITLE -> channelBuilder.iTunesTitle(value);
      case RSS_CHANNEL_ITUNES_SUMMARY -> channelBuilder.iTunesSummary(value);
      case RSS_CHANNEL_ITUNES_NEW_FEED_URL -> channelBuilder.iTunesNewFeedUrl(value);
      default -> {
        return false;
      }
    }
    return true;
  }

  private void applyToItem(RssElementContext element, String value) {
    if (itemBuilder == null) {
      return;
    }
    switch (element) {
      case RSS_CHANNEL_ITEM_TITLE -> itemBuilder.title(value);
      case RSS_CHANNEL_ITEM_PUBDATE -> itemBuilder.pubDate(value);
      case RSS_CHANNEL_ITEM_LINK -> itemBuilder.link(value);
      case RSS_CHANNEL_ITEM_DESCRIPTION -> itemBuilder.description(value);
      case RSS_CHANNEL_ITEM_CONTENT_ENCODED -> itemBuilder.contentEncoded(value);
      case RSS_CHANNEL_ITEM_DC_DESCRIPTION -> itemBuilder.dublinCoreDescription(value);
      case RSS_CHANNEL_ITEM_DC_DATE -> itemBuilder.dublinCoreDate(value);
      case RSS_CHANNEL_ITEM_DCTERMS_ABSTRACT -> itemBuilder.dublinCoreTermsAbstract(value);
      case RSS_CHANNEL_ITEM_DCTERMS_CREATED -> itemBuilder.dublinCoreTermsCreated(value);
      case RSS_CHANNEL_ITEM_DCTERMS_ISSUED -> itemBuilder.dublinCoreTermsIssued(value);
      case RSS_CHANNEL_ITEM_DCTERMS_VALID -> itemBuilder.dublinCoreTermsValid(value);
      case RSS_CHANNEL_ITEM_GOOGLE_PLAY_DESCRIPTION -> itemBuilder.googlePlayDescription(value);
      case RSS_CHANNEL_ITEM_ITUNES_TITLE -> itemBuilder.iTunesTitle(value);
      case RSS_CHANNEL_ITEM_ITUNES_SUMMARY -> itemBuilder.iTunesSummary(value);
      case RSS_CHANNEL_ITEM_ITUNES_DURATION -> itemBuilder.iTunesDuration(value);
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

  private RssElementContext resolveTitle(RssElementContext parent) {
    return resolveByParent(
        parent, RssElementContext.RSS_CHANNEL_TITLE, RssElementContext.RSS_CHANNEL_ITEM_TITLE);
  }

  private RssElementContext resolveLink(RssElementContext parent) {
    return resolveByParent(
        parent, RssElementContext.RSS_CHANNEL_LINK, RssElementContext.RSS_CHANNEL_ITEM_LINK);
  }

  private RssElementContext resolveByParent(
      RssElementContext parent, RssElementContext channelContext, RssElementContext itemContext) {

    return switch (parent) {
      case RSS_CHANNEL -> channelContext;
      case RSS_CHANNEL_ITEM -> itemContext;
      case null, default -> RssElementContext.OTHER;
    };
  }
}
