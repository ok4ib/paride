package com.ok4ib.paride.parser.vocabulary;

import com.ok4ib.paride.parser.KnownNamespaces;

public enum AtomElement implements XmlElement {
  FEED("feed"),
  ENTRY("entry"),

  // Common elements:
  SUMMARY("summary"),
  CONTENT("content"),
  LINK("link"),
  TITLE("title"),

  // Entry metadata
  PUBLISHED("published");

  private final String localName;

  AtomElement(String localName) {
    this.localName = localName;
  }

  @Override
  public String namespaceUri() {
    return KnownNamespaces.ATOM;
  }

  @Override
  public String localName() {
    return localName;
  }
}
