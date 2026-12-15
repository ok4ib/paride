package com.ok4ib.paride.model.parsing;

import java.util.List;

import com.ok4ib.paride.model.ParsingMethod;

public record ParsingReport(
    ParsingMethod detectedMethod,
    boolean incompleteDocument,
    int numberOfEntries,
    List<NamespaceDeclaration> declaredNamespaces) {

  public ParsingReport {
    detectedMethod = detectedMethod != null ? detectedMethod : ParsingMethod.UNKNOWN;

    declaredNamespaces = declaredNamespaces != null ? List.copyOf(declaredNamespaces) : List.of();
  }
}
