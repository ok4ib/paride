package com.ok4ib.paride.model.parsing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.ok4ib.paride.parser.xml.namespace.NamespaceDeclaration;
import com.ok4ib.paride.parser.xml.namespace.NamespaceRegistry;

class NamespaceRegistryTest {

  @Test
  void getDeclarationsHistoryShouldPreserveAllDeclarationsInEncounterOrder() {

    NamespaceRegistry registry = new NamespaceRegistry();
    NamespaceDeclaration original = new NamespaceDeclaration("dc", "urn:dc:original");
    NamespaceDeclaration modified = new NamespaceDeclaration("dc", "urn:dc:modified");
    NamespaceDeclaration media = new NamespaceDeclaration("media", "urn:media");

    // Root: dc = original
    registry.add(original);
    registry.startElement();

    // Child: dc = modified
    registry.add(modified);
    registry.startElement();

    // Grandchild: media = media
    registry.add(media);
    registry.startElement();
    registry.endElement();

    // Close child and restore dc = original
    registry.endElement();

    // Sibling: dc = original (duplicate declaration)
    registry.add(original);
    registry.startElement();
    registry.endElement();

    // Close root
    registry.endElement();

    assertEquals(List.of(original, modified, media, original), registry.getDeclarationsHistory());
  }

  @Test
  void addShouldRecordDeclarationWithoutActivatingIt() {
    NamespaceRegistry registry = new NamespaceRegistry();
    NamespaceDeclaration declaration =
        new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/");

    registry.add(declaration);

    assertEquals(List.of(declaration), registry.getDeclarationsHistory());
    assertTrue(registry.getActiveNamespaces().isEmpty());
  }

  @Test
  void addShouldRejectNullDeclaration() {
    NamespaceRegistry registry = new NamespaceRegistry();

    assertThrows(NullPointerException.class, () -> registry.add(null));

    assertTrue(registry.getDeclarationsHistory().isEmpty());
  }

  @Test
  void startElementShouldApplyAllPendingDeclarations() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("", "http://www.w3.org/2005/Atom"));
    registry.add(new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/"));

    registry.startElement();

    assertEquals(
        Map.of(
            "", "http://www.w3.org/2005/Atom",
            "dc", "http://purl.org/dc/elements/1.1/"),
        registry.getActiveNamespaces());
  }

  @Test
  void startElementShouldCreateScopeEvenWithoutDeclarations() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/"));
    registry.startElement();

    registry.startElement();
    registry.endElement();

    assertEquals(Map.of("dc", "http://purl.org/dc/elements/1.1/"), registry.getActiveNamespaces());
  }

  @Test
  void endElementShouldRemoveNamespacesIntroducedInCurrentScope() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/"));
    registry.startElement();

    registry.endElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());
  }

  @Test
  void endElementShouldRestorePreviousNamespaceBinding() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/"));
    registry.startElement();

    registry.add(new NamespaceDeclaration("dc", "http://purl.org/dc/terms/"));
    registry.startElement();

    assertEquals(Map.of("dc", "http://purl.org/dc/terms/"), registry.getActiveNamespaces());

    registry.endElement();

    assertEquals(Map.of("dc", "http://purl.org/dc/elements/1.1/"), registry.getActiveNamespaces());
  }

  @Test
  void endElementShouldRestoreDefaultNamespaceAfterUndeclaration() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("", "http://www.w3.org/2005/Atom"));
    registry.startElement();

    registry.add(new NamespaceDeclaration("", ""));
    registry.startElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());

    registry.endElement();

    assertEquals(Map.of("", "http://www.w3.org/2005/Atom"), registry.getActiveNamespaces());
  }

  @Test
  void endElementShouldRejectCallWithoutOpenScope() {
    NamespaceRegistry registry = new NamespaceRegistry();

    assertThrows(IllegalStateException.class, registry::endElement);
  }

  @Test
  void getDeclarationsHistoryShouldReturnImmutableSnapshot() {
    NamespaceRegistry registry = new NamespaceRegistry();

    NamespaceDeclaration first = new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/");

    registry.add(first);

    List<NamespaceDeclaration> history = registry.getDeclarationsHistory();

    registry.add(new NamespaceDeclaration("media", "http://search.yahoo.com/mrss/"));

    assertEquals(List.of(first), history);
    assertEquals(2, registry.getDeclarationsHistory().size());

    assertThrows(
        UnsupportedOperationException.class,
        () -> history.add(new NamespaceDeclaration("x", "urn:example")));
  }

  @Test
  void getActiveNamespacesShouldReturnImmutableSnapshot() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "http://purl.org/dc/elements/1.1/"));
    registry.startElement();

    Map<String, String> snapshot = registry.getActiveNamespaces();

    registry.add(new NamespaceDeclaration("media", "http://search.yahoo.com/mrss/"));
    registry.startElement();

    assertEquals(Map.of("dc", "http://purl.org/dc/elements/1.1/"), snapshot);

    assertEquals(
        Map.of(
            "dc", "http://purl.org/dc/elements/1.1/",
            "media", "http://search.yahoo.com/mrss/"),
        registry.getActiveNamespaces());

    assertThrows(UnsupportedOperationException.class, () -> snapshot.put("x", "urn:example"));
  }

  @Test
  void endElementShouldRestoreMultipleNamespaceMappings() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "urn:dc:original"));
    registry.startElement();

    registry.add(new NamespaceDeclaration("dc", "urn:dc:replacement"));
    registry.add(new NamespaceDeclaration("media", "urn:media"));
    registry.startElement();

    assertEquals(
        Map.of("dc", "urn:dc:replacement", "media", "urn:media"), registry.getActiveNamespaces());

    registry.endElement();

    assertEquals(Map.of("dc", "urn:dc:original"), registry.getActiveNamespaces());
  }

  @Test
  void namespaceDeclaredInSiblingShouldNotRemainActive() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.startElement();

    registry.add(new NamespaceDeclaration("dc", "urn:dc"));
    registry.startElement();

    registry.endElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());

    registry.startElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());
  }

  @Test
  void addShouldApplyDeclarationOnlyToNextStartedElement() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.startElement();

    registry.add(new NamespaceDeclaration("dc", "urn:dc"));

    assertTrue(registry.getActiveNamespaces().isEmpty());

    registry.startElement();

    assertEquals(Map.of("dc", "urn:dc"), registry.getActiveNamespaces());

    registry.endElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());
  }

  @Test
  void shouldHandleDocumentWithoutNamespaceDeclarations() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.startElement();
    registry.startElement();
    registry.startElement();

    assertTrue(registry.getDeclarationsHistory().isEmpty());
    assertTrue(registry.getActiveNamespaces().isEmpty());

    registry.endElement();
    registry.endElement();
    registry.endElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());
  }

  @Test
  void emptyNamespaceUriShouldRemoveNamedPrefix() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "urn:dc"));
    registry.startElement();

    registry.add(new NamespaceDeclaration("dc", ""));
    registry.startElement();

    assertTrue(registry.getActiveNamespaces().isEmpty());

    registry.endElement();

    assertEquals(Map.of("dc", "urn:dc"), registry.getActiveNamespaces());
  }

  @Test
  void redeclaringSameNamespaceShouldPreservePreviousBinding() {
    NamespaceRegistry registry = new NamespaceRegistry();

    registry.add(new NamespaceDeclaration("dc", "urn:dc"));
    registry.startElement();

    registry.add(new NamespaceDeclaration("dc", "urn:dc"));
    registry.startElement();

    registry.endElement();

    assertEquals(Map.of("dc", "urn:dc"), registry.getActiveNamespaces());
  }
}
