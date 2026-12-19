package com.ok4ib.paride.parser;

import java.util.Objects;

public record ParsingAttempt(ParsedXml parsedXml, ParsingReport parsingReport) {
  public ParsingAttempt {
    Objects.requireNonNull(parsedXml, "parsedXml must not be null");
    Objects.requireNonNull(parsingReport, "parsingReport must not be null");
  }
}
