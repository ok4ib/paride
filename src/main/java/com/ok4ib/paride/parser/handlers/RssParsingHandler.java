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
 * SAX handler that parses RSS 2.0 documents into the native {@link RssFeed} model.
 *
 * <p>Recognizes core RSS {@code channel} and {@code item} elements as well as supported extension
 * vocabularies ({@code content}, Dublin Core, Dublin Core Terms, Google Play, and iTunes). Elements
 * are resolved by namespace URI and local name independently of XML prefixes, and their semantic
 * roles are determined by {@link Scope} and nesting context.
 *
 * <p>Supports partial parsing when a document is truncated or incomplete, retaining channel and
 * item data collected before termination.
 *
 * <p><strong>Lifecycle and thread safety:</strong> this handler holds mutable per-document state
 * ({@link RssFeedBuilder}, {@link RssChannelBuilder}, {@link RssItemBuilder}, and cached {@link
 * RssFeed}) and is <em>not</em> thread-safe. Create a new instance for each parsing run.
 */
public final class RssParsingHandler
    extends XmlParsingHandler<RssParsingHandler.ScopedElement, RssFeed> {

  /** Structural and semantic scope of an element within an RSS document. */
  private enum Scope {
    /** Document root ({@code <rss>}). */
    ROOT,
    /** Feed channel container or direct child in channel scope. */
    CHANNEL,
    /** Feed item container or direct child in item scope. */
    ITEM,
    /** Unrecognized, out-of-place, or unsupported element. */
    OTHER
  }

  /**
   * Pairs an element's structural {@link Scope} with its resolved {@link XmlElement} identity.
   *
   * <p>The scope identifies where the element is valid, while the element identifies the XML
   * vocabulary element itself.
   *
   * @param scope the enclosing scope of the element
   * @param element the resolved vocabulary element, or {@code null} for {@link #OTHER}
   */
  public record ScopedElement(Scope scope, XmlElement element) {
    /** Sentinel context for elements ignored or outside valid RSS scopes. */
    public static final ScopedElement OTHER = new ScopedElement(Scope.OTHER, null);
  }

  /** Maps supported vocabulary elements in channel scope to {@link RssChannelBuilder} setters. */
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

  /** Maps supported vocabulary elements in item scope to {@link RssItemBuilder} setters. */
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

  /**
   * Initializes the corresponding builder when a structural RSS element opens.
   *
   * @param uri the Namespace URI, or the empty string if none
   * @param localName the local name without prefix
   * @param qName the raw qualified XML name
   * @param element the resolved context for the opening element
   * @param parent the enclosing element context, or {@code null} at document root
   * @param attributes attributes attached to the opening element
   */
  @Override
  protected void onElementStart(
      String uri,
      String localName,
      String qName,
      ScopedElement element,
      ScopedElement parent,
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

  /**
   * Resolves an XML element according to its namespace, local name and immediate parent.
   *
   * <p>RSS elements are recognized only when they appear in their expected XML context. Elements in
   * unsupported or unexpected contexts are treated as {@link ScopedElement#OTHER}.
   *
   * @param uri the Namespace URI, or the empty string if none
   * @param localName the local name without prefix
   * @param parent the enclosing element context, or {@code null} at document root
   * @return the resolved {@link ScopedElement}, or {@link ScopedElement#OTHER} if unsupported or
   *     out of scope
   */
  @Override
  protected ScopedElement resolveElement(String uri, String localName, ScopedElement parent) {
    XmlElement element = elementResolver.resolve(uri, localName).orElse(null);
    if (element == null) {
      return ScopedElement.OTHER;
    }

    if (element == RssElement.RSS) {
      return parent == null ? new ScopedElement(Scope.ROOT, element) : ScopedElement.OTHER;
    }
    if (element == RssElement.CHANNEL) {
      return parent != null && parent.scope() == Scope.ROOT
          ? new ScopedElement(Scope.CHANNEL, element)
          : ScopedElement.OTHER;
    }
    if (element == RssElement.ITEM) {
      return parent != null
              && parent.scope() == Scope.CHANNEL
              && parent.element() == RssElement.CHANNEL
          ? new ScopedElement(Scope.ITEM, element)
          : ScopedElement.OTHER;
    }

    if (parent != null
        && parent.element() == RssElement.CHANNEL
        && CHANNEL_APPLIERS.containsKey(element)) {
      return new ScopedElement(Scope.CHANNEL, element);
    }

    if (parent != null
        && parent.element() == RssElement.ITEM
        && ITEM_APPLIERS.containsKey(element)) {
      return new ScopedElement(Scope.ITEM, element);
    }

    return ScopedElement.OTHER;
  }

  @Override
  protected void processClosingElement(ScopedElement element, ScopedElement parent, String value) {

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

    if (element.scope() == Scope.OTHER) {
      return;
    }

    applyValue(element.scope(), element.element(), value);
  }

  /**
   * Invokes the applier registered for {@code element} on {@code builder} if all inputs are
   * non-null.
   *
   * @param appliers lookup table mapping vocabulary elements to builder setters
   * @param builder target builder instance
   * @param element vocabulary element whose setter should be invoked
   * @param value text value to apply
   * @param <B> builder type
   */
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

  /**
   * Dispatches {@code value} to the channel or item applier map according to {@code scope}.
   *
   * @param scope active element scope
   * @param element vocabulary element being closed
   * @param value accumulated text content
   */
  private void applyValue(Scope scope, XmlElement element, String value) {
    switch (scope) {
      case CHANNEL -> applyIfPresent(CHANNEL_APPLIERS, channelBuilder, element, value);
      case ITEM -> applyIfPresent(ITEM_APPLIERS, itemBuilder, element, value);
      default -> {}
    }
  }

  /**
   * Returns the parsed {@link RssFeed}, caching the built instance across repeated calls.
   *
   * @return an {@link Optional} containing the parsed feed, or empty if no {@code <rss>} root was
   *     encountered
   */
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

  /**
   * Builds a {@link ParsingReport} summarizing completion status and parsed item count.
   *
   * @return the parsing report for this RSS run
   */
  @Override
  public ParsingReport getReport() {
    int entryCount =
        getParsedData()
            .map(feed -> feed.channel() != null ? feed.channel().items().size() : 0)
            .orElse(0);

    return new ParsingReport(ParsingMethod.RSS, incompleteDocument, entryCount, List.of());
  }
}
