package com.ok4ib.paride.parser.model.rss;

import java.util.ArrayList;
import java.util.List;

public final class RssChannelBuilder {

  private String title;
  private String link;
  private String ttl;
  private String skipHours;
  private String skipDays;
  private String dublinCoreDescription;
  private String dublinCoreDate;
  private String dublinCoreTermsAbstract;
  private String dublinCoreTermsCreated;
  private String dublinCoreTermsIssued;
  private String dublinCoreTermsValid;
  private String googlePlayDescription;
  private String googlePlayNewFeedUrl;
  private String iTunesTitle;
  private String iTunesSummary;
  private String iTunesNewFeedUrl;

  private final List<RssItem> items = new ArrayList<>();

  public RssChannelBuilder title(String title) {
    this.title = title;
    return this;
  }

  public RssChannelBuilder link(String link) {
    this.link = link;
    return this;
  }

  public RssChannelBuilder ttl(String ttl) {
    this.ttl = ttl;
    return this;
  }

  public RssChannelBuilder skipHours(String skipHours) {
    this.skipHours = skipHours;
    return this;
  }

  public RssChannelBuilder skipDays(String skipDays) {
    this.skipDays = skipDays;
    return this;
  }

  public RssChannelBuilder dublinCoreDescription(String dublinCoreDescription) {
    this.dublinCoreDescription = dublinCoreDescription;
    return this;
  }

  public RssChannelBuilder dublinCoreDate(String dublinCoreDate) {
    this.dublinCoreDate = dublinCoreDate;
    return this;
  }

  public RssChannelBuilder dublinCoreTermsAbstract(String dublinCoreTermsAbstract) {
    this.dublinCoreTermsAbstract = dublinCoreTermsAbstract;
    return this;
  }

  public RssChannelBuilder dublinCoreTermsCreated(String dublinCoreTermsCreated) {
    this.dublinCoreTermsCreated = dublinCoreTermsCreated;
    return this;
  }

  public RssChannelBuilder dublinCoreTermsIssued(String dublinCoreTermsIssued) {
    this.dublinCoreTermsIssued = dublinCoreTermsIssued;
    return this;
  }

  public RssChannelBuilder dublinCoreTermsValid(String dublinCoreTermsValid) {
    this.dublinCoreTermsValid = dublinCoreTermsValid;
    return this;
  }

  public RssChannelBuilder googlePlayDescription(String googlePlayDescription) {
    this.googlePlayDescription = googlePlayDescription;
    return this;
  }

  public RssChannelBuilder googlePlayNewFeedUrl(String googlePlayNewFeedUrl) {
    this.googlePlayNewFeedUrl = googlePlayNewFeedUrl;
    return this;
  }

  public RssChannelBuilder iTunesTitle(String iTunesTitle) {
    this.iTunesTitle = iTunesTitle;
    return this;
  }

  public RssChannelBuilder iTunesSummary(String iTunesSummary) {
    this.iTunesSummary = iTunesSummary;
    return this;
  }

  public RssChannelBuilder iTunesNewFeedUrl(String iTunesNewFeedUrl) {
    this.iTunesNewFeedUrl = iTunesNewFeedUrl;
    return this;
  }

  public RssChannelBuilder addItem(RssItem item) {
    items.add(item);
    return this;
  }

  public RssChannel build() {
    return new RssChannel(
        title,
        link,
        ttl,
        skipHours,
        skipDays,
        dublinCoreDescription,
        dublinCoreDate,
        dublinCoreTermsAbstract,
        dublinCoreTermsCreated,
        dublinCoreTermsIssued,
        dublinCoreTermsValid,
        googlePlayDescription,
        googlePlayNewFeedUrl,
        iTunesTitle,
        iTunesSummary,
        iTunesNewFeedUrl,
        items);
  }
}
