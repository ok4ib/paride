package com.ok4ib.paride.parser.xml.vocabulary;

/**
 * Contains the namespace URIs of XML vocabularies known and relevant to Paride.
 *
 * <p>Namespace URIs are used to identify XML vocabularies independently of the prefixes chosen by
 * individual documents.
 *
 * <p>Knowing a namespace does not imply support for all its elements. Support is generally limited
 * to specific elements or features.
 */
public final class KnownNamespaces {

  /** Atom Syndication Format namespace. */
  public static final String ATOM = "http://www.w3.org/2005/Atom";

  /** RSS Content Module namespace. */
  public static final String CONTENT = "http://purl.org/rss/1.0/modules/content/";

  /** Dublin Core Metadata Element Set 1.1 namespace. */
  public static final String DC = "http://purl.org/dc/elements/1.1/";

  /** Dublin Core Metadata Terms namespace. */
  public static final String DCTERMS = "http://purl.org/dc/terms/";

  /** iTunes podcast namespace. */
  public static final String ITUNES = "http://www.itunes.com/dtds/podcast-1.0.dtd";

  /**
   * Google Play Podcasts extension namespace.
   *
   * <p>Paride currently supports only the {@code new-feed-url} element.
   */
  public static final String GOOGLE_PLAY = "http://www.google.com/schemas/play-podcasts/1.0";

  /** RSS 1.0 Syndication Module namespace. */
  public static final String SYNDICATION = "http://purl.org/rss/1.0/modules/syndication/";

  /** XHTML namespace. */
  public static final String XHTML = "http://www.w3.org/1999/xhtml";

  /** Prevents instantiation. */
  private KnownNamespaces() {}
}
