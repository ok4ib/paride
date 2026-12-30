package com.ok4ib.paride.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ok4ib.paride.parser.xml.vocabulary.AtomElement;
import com.ok4ib.paride.parser.xml.vocabulary.ContentElement;
import com.ok4ib.paride.parser.xml.vocabulary.DublinCoreElement;
import com.ok4ib.paride.parser.xml.vocabulary.DublinCoreTermsElement;
import com.ok4ib.paride.parser.xml.vocabulary.GooglePlayElement;
import com.ok4ib.paride.parser.xml.vocabulary.ITunesElement;
import com.ok4ib.paride.parser.xml.vocabulary.KnownNamespaces;
import com.ok4ib.paride.parser.xml.vocabulary.RssElement;
import com.ok4ib.paride.parser.xml.vocabulary.SyndicationElement;
import com.ok4ib.paride.parser.xml.vocabulary.XmlElement;
import com.ok4ib.paride.parser.xml.vocabulary.XmlElementResolver;

class XmlElementResolverTest {

  private final XmlElementResolver resolver = new XmlElementResolver();

  @Test
  void resolvesElementByNamespaceUriAndLocalName() {
    assertEquals(
        ContentElement.ENCODED, resolver.resolve(KnownNamespaces.CONTENT, "encoded").orElseThrow());
  }

  @Test
  void resolvesElementsWithSameLocalNameInDifferentNamespaces() {
    assertEquals(RssElement.TITLE, resolver.resolve("", "title").orElseThrow());

    assertEquals(
        ITunesElement.TITLE, resolver.resolve(KnownNamespaces.ITUNES, "title").orElseThrow());
    assertNotEquals(
        resolver.resolve("", "title").orElseThrow(),
        resolver.resolve(KnownNamespaces.ITUNES, "title").orElseThrow());
  }

  @Test
  void returnsEmptyWhenElementIsUnknown() {
    assertTrue(resolver.resolve(KnownNamespaces.CONTENT, "unknown element").isEmpty());
  }

  @Test
  void returnsEmptyWhenNamespaceIsUnknown() {
    assertTrue(resolver.resolve("urn:unknown", "title").isEmpty());
  }

  @Test
  void rejectsNullNamespaceUri() {
    assertThrows(NullPointerException.class, () -> resolver.resolve(null, "title"));
  }

  @Test
  void rejectsNullLocalName() {
    assertThrows(NullPointerException.class, () -> resolver.resolve("", null));
  }

  @Test
  void exposesAllSupportedElements() {
    Set<XmlElement> expected = new HashSet<>();

    expected.addAll(List.of(RssElement.values()));
    expected.addAll(List.of(AtomElement.values()));
    expected.addAll(List.of(ContentElement.values()));
    expected.addAll(List.of(DublinCoreElement.values()));
    expected.addAll(List.of(DublinCoreTermsElement.values()));
    expected.addAll(List.of(SyndicationElement.values()));
    expected.addAll(List.of(ITunesElement.values()));
    expected.addAll(List.of(GooglePlayElement.values()));

    assertEquals(expected, Set.copyOf(resolver.supportedElements()));
  }

  @Test
  void supportedElementsAreImmutable() {
    Collection<XmlElement> elements = resolver.supportedElements();

    assertThrows(UnsupportedOperationException.class, () -> elements.clear());
  }
}
