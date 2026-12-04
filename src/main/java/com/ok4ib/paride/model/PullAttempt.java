package com.ok4ib.paride.model;

import java.time.Instant;
import java.util.Objects;

import com.ok4ib.paride.model.http.HttpReport;
import com.ok4ib.paride.model.parsing.ParsingAttempt;

public record PullAttempt(
        HttpReport httpReport,
        ParsingAttempt parsingAttempt,
        Instant fetchedAt
) {
    public PullAttempt {
        Objects.requireNonNull(httpReport, "httpReport must not be null");
        Objects.requireNonNull(parsingAttempt, "parsingAttempt must not be null");
        Objects.requireNonNull(fetchedAt, "fetchedAt must not be null");
    }
}