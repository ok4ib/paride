package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

/**
 * Represents the Dublin Core Terms elements supported by Paride's RSS parser.
 *
 * @see <a
 *     href="https://www.data2type.de/en/xml-xslt-xslfo/newsfeeds-rss-atom/rss-1-0-module/mod-dcterms/">
 *     RSS 1.0 Module: Qualified Dublin Core </a>
 */
public enum DublinCoreTermsElement implements XmlElement {
  ABSTRACT("abstract"),
  CREATED("created"),
  ISSUED("issued"),
  MODIFIED("modified"),
  VALID("valid");

  private final String localName;

  DublinCoreTermsElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.DCTERMS;
  }

  @Override
  public String localName() {
    return localName;
  }
}
