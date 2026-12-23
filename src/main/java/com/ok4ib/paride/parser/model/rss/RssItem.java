package com.ok4ib.paride.parser.model.rss;

public record RssItem(
    String title,
    String link,
    String description,
    String pubDate,
    String contentEncoded,
    String dublinCoreDescription,
    String dublinCoreDate,
    String dublinCoreTermsAbstract,
    String dublinCoreTermsCreated,
    String dublinCoreTermsIssued,
    String dublinCoreTermsValid,
    String googlePlayDescription,
    String iTunesTitle,
    String iTunesSummary,
    String iTunesDuration) {}
