package com.ok4ib.paride.parser.model.rss;

import java.util.List;

public record RssChannel(
    String title,
    String link,
    String ttl,
    String skipHours,
    String skipDays,
    String dublinCoreDescription,
    String dublinCoreDate,
    String dublinCoreTermsAbstract,
    String dublinCoreTermsCreated,
    String dublinCoreTermsIssued,
    String dublinCoreTermsValid,
    String googlePlayDescription,
    String googlePlayNewFeedUrl,
    String iTunesTitle,
    String iTunesSummary,
    String iTunesNewFeedUrl,
    List<RssItem> items) {
  public RssChannel {
    items = items == null ? List.of() : List.copyOf(items);
  }
}