package com.ok4ib.paride.parser.rss.model;

public final class RssItemBuilder {

  private String title;
  private String link;
  private String description;
  private String pubDate;
  private String contentEncoded;
  private String dublinCoreDescription;
  private String dublinCoreDate;
  private String dublinCoreTermsAbstract;
  private String dublinCoreTermsCreated;
  private String dublinCoreTermsIssued;
  private String dublinCoreTermsValid;
  private String googlePlayDescription;
  private String iTunesTitle;
  private String iTunesSummary;
  private String iTunesDuration;

  public RssItemBuilder title(String title) {
    this.title = title;
    return this;
  }

  public RssItemBuilder link(String link) {
    this.link = link;
    return this;
  }

  public RssItemBuilder description(String description) {
    this.description = description;
    return this;
  }

  public RssItemBuilder pubDate(String pubDate) {
    this.pubDate = pubDate;
    return this;
  }

  public RssItemBuilder contentEncoded(String contentEncoded) {
    this.contentEncoded = contentEncoded;
    return this;
  }

  public RssItemBuilder dublinCoreDescription(String dublinCoreDescription) {
    this.dublinCoreDescription = dublinCoreDescription;
    return this;
  }

  public RssItemBuilder dublinCoreDate(String dublinCoreDate) {
    this.dublinCoreDate = dublinCoreDate;
    return this;
  }

  public RssItemBuilder dublinCoreTermsAbstract(String dublinCoreTermsAbstract) {
    this.dublinCoreTermsAbstract = dublinCoreTermsAbstract;
    return this;
  }

  public RssItemBuilder dublinCoreTermsCreated(String dublinCoreTermsCreated) {
    this.dublinCoreTermsCreated = dublinCoreTermsCreated;
    return this;
  }

  public RssItemBuilder dublinCoreTermsIssued(String dublinCoreTermsIssued) {
    this.dublinCoreTermsIssued = dublinCoreTermsIssued;
    return this;
  }

  public RssItemBuilder dublinCoreTermsValid(String dublinCoreTermsValid) {
    this.dublinCoreTermsValid = dublinCoreTermsValid;
    return this;
  }

  public RssItemBuilder googlePlayDescription(String googlePlayDescription) {
    this.googlePlayDescription = googlePlayDescription;
    return this;
  }

  public RssItemBuilder iTunesTitle(String iTunesTitle) {
    this.iTunesTitle = iTunesTitle;
    return this;
  }

  public RssItemBuilder iTunesSummary(String iTunesSummary) {
    this.iTunesSummary = iTunesSummary;
    return this;
  }

  public RssItemBuilder iTunesDuration(String iTunesDuration) {
    this.iTunesDuration = iTunesDuration;
    return this;
  }

  public RssItem build() {
    return new RssItem(
        title,
        link,
        description,
        pubDate,
        contentEncoded,
        dublinCoreDescription,
        dublinCoreDate,
        dublinCoreTermsAbstract,
        dublinCoreTermsCreated,
        dublinCoreTermsIssued,
        dublinCoreTermsValid,
        googlePlayDescription,
        iTunesTitle,
        iTunesSummary,
        iTunesDuration);
  }
}
