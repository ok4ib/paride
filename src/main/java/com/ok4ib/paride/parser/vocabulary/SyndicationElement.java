package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

/**
 * Represents the elements defined by the RSS Syndication Module.
 *
 * @see <a href="http://web.resource.org/rss/1.0/modules/syndication/">RSS 1.0 Syndication Module
 *     Specification </a>
 */
public enum SyndicationElement implements XmlElement {
  UPDATE_PERIOD("updatePeriod"),
  UPDATE_FREQUENCY("updateFrequency"),
  UPDATE_BASE("updateBase");

  private final String localName;

  SyndicationElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.SYNDICATION;
  }

  @Override
  public String localName() {
    return localName;
  }
}
