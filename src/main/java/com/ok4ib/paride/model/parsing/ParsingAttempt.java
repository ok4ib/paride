package com.ok4ib.paride.model.parsing;

import java.util.Objects;

import com.ok4ib.paride.parser.ParsedXml;

public record ParsingAttempt(
        ParsedXml parsedXml,
        ParsingReport parsingReport
) {
    public ParsingAttempt {
        Objects.requireNonNull(parsedXml, "parsedXml must not be null");
        Objects.requireNonNull(parsingReport, "parsingReport must not be null");
    }
}