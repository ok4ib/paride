package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

/**
 * Represents the Google Play Podcasts XML elements currently supported by Paride.
 *
 * <p>Each constant identifies an XML element by its namespace URI and local name.
 *
 * @see <a href="https://www.google.com/schemas/play-podcasts/1.0/">Google Play Podcasts
 *     RSS Feed Specifications </a>
 */
public enum GooglePlayElement implements XmlElement {
  DESCRIPTION("description"),
  NEW_FEED_URL("new-feed-url");

  private final String localName;

  GooglePlayElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.GOOGLE_PLAY;
  }

  @Override
  public String localName() {
    return localName;
  }
}
