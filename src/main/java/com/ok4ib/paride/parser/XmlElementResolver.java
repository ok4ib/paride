package com.ok4ib.paride.parser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.parser.vocabulary.AtomElement;
import com.ok4ib.paride.parser.vocabulary.ContentElement;
import com.ok4ib.paride.parser.vocabulary.DublinCoreElement;
import com.ok4ib.paride.parser.vocabulary.DublinCoreTermsElement;
import com.ok4ib.paride.parser.vocabulary.GooglePlayElement;
import com.ok4ib.paride.parser.vocabulary.ITunesElement;
import com.ok4ib.paride.parser.vocabulary.RssElement;
import com.ok4ib.paride.parser.vocabulary.SyndicationElement;
import com.ok4ib.paride.parser.vocabulary.XmlElement;

/**
 * Resolves XML elements supported by Paride using their namespace URI and local name.
 *
 * <p>Element prefixes are deliberately ignored because XML namespace identity is independent of the
 * prefix chosen by the document.
 */
public final class XmlElementResolver {

  private static final Map<ElementKey, XmlElement> ELEMENTS = loadSupportedElements();

  /**
   * Resolves an XML element by its namespace URI and local name.
   *
   * @param namespaceUri the namespace URI, or an empty string for no namespace
   * @param localName the local name
   * @return the matching element, or an empty Optional if it is not supported
   */
  public Optional<XmlElement> resolve(String namespaceUri, String localName) {
    Objects.requireNonNull(namespaceUri, "namespaceUri must not be null");
    Objects.requireNonNull(localName, "localName must not be null");

    return Optional.ofNullable(ELEMENTS.get(new ElementKey(namespaceUri, localName)));
  }

  /**
   * Returns all XML elements supported by Paride.
   *
   * @return an immutable collection of supported XML elements
   */
  public Collection<XmlElement> supportedElements() {
    return ELEMENTS.values();
  }

  private static Map<ElementKey, XmlElement> loadSupportedElements() {
    List<XmlElement> elements = new ArrayList<>();

    elements.addAll(List.of(RssElement.values()));
    elements.addAll(List.of(AtomElement.values()));
    elements.addAll(List.of(ContentElement.values()));
    elements.addAll(List.of(DublinCoreElement.values()));
    elements.addAll(List.of(DublinCoreTermsElement.values()));
    elements.addAll(List.of(SyndicationElement.values()));
    elements.addAll(List.of(ITunesElement.values()));
    elements.addAll(List.of(GooglePlayElement.values()));

    Map<ElementKey, XmlElement> index = new HashMap<>();

    for (XmlElement element : elements) {
      ElementKey key = new ElementKey(element.namespaceUri(), element.localName());

      if (index.putIfAbsent(key, element) != null) {
        throw new IllegalStateException("Duplicate XML element declaration: " + key);
      }
    }

    return Map.copyOf(index);
  }

  private record ElementKey(String namespaceUri, String localName) {

    private ElementKey {
      Objects.requireNonNull(namespaceUri, "namespaceUri must not be null");
      Objects.requireNonNull(localName, "localName must not be null");
    }
  }
}
