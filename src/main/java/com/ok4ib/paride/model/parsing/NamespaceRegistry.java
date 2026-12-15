package com.ok4ib.paride.model.parsing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Maintains the history and current validity of XML namespace declarations.
 *
 * <p>Namespace declarations are recorded in encounter order and applied to the namespace context of
 * the element to which they belong.
 *
 * <p>Each element introduces a namespace scope. When an element ends, the namespace bindings
 * modified in its scope are restored to their previous values.
 *
 * <p>The registry must receive namespace declarations through {@link #add(NamespaceDeclaration)}
 * before the corresponding {@link #startElement()} call, and must receive one {@link #endElement()}
 * call for every started element.
 */
public final class NamespaceRegistry {

  private record PreviousMapping(String prefix, boolean previouslyBound, String previousUri) {}

  private final List<NamespaceDeclaration> declarationsHistory = new ArrayList<>();

  private final List<NamespaceDeclaration> pendingDeclarations = new ArrayList<>();

  private final Map<String, String> activeNamespaces = new LinkedHashMap<>();

  /**
   * Stack of namespace scopes. Each XML element can declare multiple namespaces, so previous
   * mappings are grouped in a list.
   */
  private final Deque<List<PreviousMapping>> namespaceScopes = new ArrayDeque<>();

  /**
   * Records a namespace declaration for the next element.
   *
   * <p>The declaration is added to the historical record immediately, but its mapping should become
   * active at the start of an element, when {@link #startElement()} is called.
   *
   * @param declaration the namespace declaration to record
   * @throws NullPointerException if the declaration is null
   */
  public void add(NamespaceDeclaration declaration) {
    Objects.requireNonNull(declaration);

    declarationsHistory.add(declaration);
    pendingDeclarations.add(declaration);
  }

  /**
   * Begins a new element scope and applies its pending namespace declarations.
   *
   * <p>Previous mappings are saved so that they can be restored when {@link #endElement()} is
   * called.
   *
   * <p>An empty namespace URI represents a namespace undeclaration. In this case, the corresponding
   * prefix is removed from the active namespace context.
   */
  public void startElement() {
    List<PreviousMapping> previousMappings = new ArrayList<>();

    for (NamespaceDeclaration declaration : pendingDeclarations) {
      savePreviousMapping(declaration, previousMappings);
      updateActiveNamespace(declaration);
    }

    namespaceScopes.push(List.copyOf(previousMappings));
    pendingDeclarations.clear();
  }

  /**
   * Ends the current element scope and restores its previous namespace mappings.
   *
   * <p>Mappings introduced or modified in the current scope are undone. Bindings inherited from
   * enclosing scopes become active again.
   *
   * @throws IllegalStateException if no element scope is currently open
   */
  public void endElement() {
    if (namespaceScopes.isEmpty()) {
      throw new IllegalStateException("No open namespace scope");
    }

    List<PreviousMapping> previousMappings = namespaceScopes.pop();

    /*
     * restore the previous mappings in reverse order
     */
    for (int i = previousMappings.size() - 1; i >= 0; i--) {
      restorePreviousMapping(previousMappings.get(i));
    }
  }

  /**
   * Returns the complete history of namespace declarations.
   *
   * @return an immutable list preserving declaration encounter order
   */
  public List<NamespaceDeclaration> getDeclarations() {
    return List.copyOf(declarationsHistory);
  }

  /**
   * Returns the namespace bindings active in the current element scope.
   *
   * <p>The returned map is an immutable snapshot. The empty prefix represents the default
   * namespace.
   *
   * @return an unmodifiable map of currently active prefix-to-URI bindings
   */
  public Map<String, String> getActiveNamespaces() {
    return Collections.unmodifiableMap(new LinkedHashMap<>(activeNamespaces));
  }

  private void savePreviousMapping(
      NamespaceDeclaration declaration, List<PreviousMapping> previousMappings) {

    String prefix = declaration.prefix();

    boolean previouslyBound = activeNamespaces.containsKey(prefix);
    String previousUri = activeNamespaces.get(prefix);

    previousMappings.add(new PreviousMapping(prefix, previouslyBound, previousUri));
  }

  private void updateActiveNamespace(NamespaceDeclaration declaration) {
    String prefix = declaration.prefix();

    if (declaration.uri().isEmpty()) {
      activeNamespaces.remove(prefix);
    } else {
      activeNamespaces.put(prefix, declaration.uri());
    }
  }

  private void restorePreviousMapping(PreviousMapping previous) {
    if (previous.previouslyBound()) {
      activeNamespaces.put(previous.prefix(), previous.previousUri());
    } else {
      activeNamespaces.remove(previous.prefix());
    }
  }
}
