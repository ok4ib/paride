package com.ok4ib.paride.model.parsing;

import java.util.Map;

import com.ok4ib.paride.model.ParsingMethod;

public record ParsingReport(
    ParsingMethod detectedMethod,
    boolean incompleteDocument,
    int numberOfEntries,
    Map<String, String> declaredNamespaces) {

  public ParsingReport {
    detectedMethod = detectedMethod != null ? detectedMethod : ParsingMethod.UNKNOWN;

    declaredNamespaces = declaredNamespaces != null ? Map.copyOf(declaredNamespaces) : Map.of();
  }
}
