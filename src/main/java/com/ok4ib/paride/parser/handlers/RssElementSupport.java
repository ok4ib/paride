package com.ok4ib.paride.parser.handlers;

import java.util.Map;
import java.util.function.BiConsumer;

import com.ok4ib.paride.parser.model.rss.RssChannelBuilder;
import com.ok4ib.paride.parser.model.rss.RssItemBuilder;
import com.ok4ib.paride.parser.vocabulary.ContentElement;
import com.ok4ib.paride.parser.vocabulary.DublinCoreElement;
import com.ok4ib.paride.parser.vocabulary.DublinCoreTermsElement;
import com.ok4ib.paride.parser.vocabulary.GooglePlayElement;
import com.ok4ib.paride.parser.vocabulary.ITunesElement;
import com.ok4ib.paride.parser.vocabulary.RssElement;
import com.ok4ib.paride.parser.vocabulary.XmlElement;

/**
 * Defines the RSS XML elements supported by the parser and how their values are applied to the
 * corresponding builders.
 *
 * <p>Separate support mappings are maintained for channel and item elements.
 */
final class RssElementSupport {

  /** Maps supported vocabulary elements in channel scope to {@link RssChannelBuilder} setters. */
  static final Map<XmlElement, BiConsumer<RssChannelBuilder, String>> CHANNEL_APPLIERS =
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

  /** Maps supported vocabulary elements in item scope to {@link RssItemBuilder} setters. */
  static final Map<XmlElement, BiConsumer<RssItemBuilder, String>> ITEM_APPLIERS =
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

  static void applyChannelIfPresent(RssChannelBuilder builder, XmlElement element, String value) {
    applyIfPresent(CHANNEL_APPLIERS, builder, element, value);
  }

  static void applyItemIfPresent(RssItemBuilder builder, XmlElement element, String value) {
    applyIfPresent(ITEM_APPLIERS, builder, element, value);
  }

  static boolean supportsChannelElement(XmlElement element) {
    return CHANNEL_APPLIERS.containsKey(element);
  }

  static boolean supportsItemElement(XmlElement element) {
    return ITEM_APPLIERS.containsKey(element);
  }

  /**
   * Applies the registered applier to the builder if both the builder and applier are available.
   *
   * @param appliers mapping of XML elements to builder appliers
   * @param builder target builder
   * @param element XML vocabulary element
   * @param value text value associated with the element
   */
  private static <B> void applyIfPresent(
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
}
