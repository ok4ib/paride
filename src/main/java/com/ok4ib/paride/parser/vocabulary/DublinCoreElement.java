package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

/**
 * Represents the some of the elements defined by the Dublin Core module for RSS 1.0.
 *
 * @see <a href="https://web.resource.org/rss/1.0/modules/dc/">RSS 1.0 Dublin Core Module
 *     Specification </a>
 */
public enum DublinCoreElement implements XmlElement {
  DESCRIPTION("description"),
  DATE("date"),
  IDENTIFIER("identifier");

  private final String localName;

  DublinCoreElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.DC;
  }

  @Override
  public String localName() {
    return localName;
  }
}
