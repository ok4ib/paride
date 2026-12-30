package com.ok4ib.paride.parser.xml.vocabulary;

/**
 * Represents the RSS 2.0 XML elements currently supported by Paride.
 *
 * <p>Each constant identifies an XML element by its namespace URI and local name. Context-dependent
 * semantics, such as distinguishing a channel title from an item title, are handled separately by
 * the parser.
 *
 * <p>RSS 2.0 elements do not belong to an XML namespace, so the namespace URI is an empty string.
 *
 * <p>Feed {@code guid} elements are intentionally not supported because real-world feeds frequently
 * reuse, omit, or misconfigure them (including {@code isPermaLink}), making them unreliable as a
 * primary deduplication key compared to Paride's own entry fingerprinting.
 */
public enum RssElement implements XmlElement {
  RSS("rss"),
  CHANNEL("channel"),
  ITEM("item"),
  TITLE("title"),
  LINK("link"),
  PUB_DATE("pubDate"),
  DESCRIPTION("description"),
  TTL("ttl"),
  SKIP_HOURS("skipHours"),
  SKIP_DAYS("skipDays");

  private final String localName;

  RssElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return "";
  }

  @Override
  public String localName() {
    return localName;
  }
}
