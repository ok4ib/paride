package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

/**
 * Represents the iTunes podcast elements currently supported by Paride.
 *
 * <p>Each constant identifies an XML element by its namespace URI and local name. Context-dependent
 * semantics are handled separately by the parser.
 *
 * @see <a href="https://podcasters.apple.com/support/823-podcast-requirements">Apple Podcasts
 *     Requirements </a>
 */
public enum ITunesElement implements XmlElement {
  TITLE("title"),
  SUMMARY("summary"),
  NEW_FEED_URL("new-feed-url"),
  DURATION("duration");

  private final String localName;

  ITunesElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.ITUNES;
  }

  @Override
  public String localName() {
    return localName;
  }
}
