package com.ok4ib.paride.model.subscription;

import java.util.List;

import com.ok4ib.paride.fetcher.HttpReport;
import com.ok4ib.paride.model.entry.NewWebEntry;
import com.ok4ib.paride.parser.ParsingReport;

public record RefreshResult(
    List<NewWebEntry> entries, HttpReport httpReport, ParsingReport parsingReport) {}
