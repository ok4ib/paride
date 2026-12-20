package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

/** Represents the XML elements defined by the RSS Content Module. */
public enum ContentElement implements XmlElement {
  ENCODED("encoded");

  private final String localName;

  ContentElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.CONTENT;
  }

  @Override
  public String localName() {
    return localName;
  }
}
