package com.ok4ib.paride.webui.subscriptions;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.util.HtmlUtils;
import com.ok4ib.paride.webui.cache.LocalizedPageCache;

public final class SubscriptionsRenderer {

  public String render(List<SavedSubscription> sources, Locale locale) {
    Objects.requireNonNull(sources);
    Objects.requireNonNull(locale);

    Messages messages = new Messages(locale);

    return LocalizedPageCache.getPage("subscriptions.html", "subscriptions.title", "subscriptions.heading", locale)
        .replace("{{subscriptionsRows}}", buildRowsHtml(sources, messages))
        .replace("{{tableId}}", escape(messages.get("subscriptions.table.id")))
        .replace("{{tableWebsite}}", escape(messages.get("subscriptions.table.website")))
        .replace(
            "{{tableParsingMethod}}", escape(messages.get("subscriptions.table.parsingMethod")));
  }

  private String buildRowsHtml(List<SavedSubscription> sources, Messages messages) {

    if (sources.isEmpty()) {
      return buildEmptyRowHtml(messages);
    }

    StringBuilder builder = new StringBuilder();

    for (SavedSubscription source : sources) {
      builder.append(buildSourceRowHtml(source));
    }

    return builder.toString();
  }

  private String buildSourceRowHtml(SavedSubscription source) {

    return "<tr>"
        + buildIdCellHtml(source)
        + buildNameCellHtml(source)
        + buildParsingMethodCellHtml(source)
        + "</tr>";
  }

  private String buildNameCellHtml(SavedSubscription source) {

    String safeName = escape(source.title() != null ? source.title() : "-");

    if (source.websiteUrl() == null) {
      return "<td>" + safeName + "</td>";
    }

    return "<td>" + buildWebsiteLinkHtml(source.websiteUrl(), safeName) + "</td>";
  }

  private String buildIdCellHtml(SavedSubscription source) {
    return "<td>" + escape(String.valueOf(source.id())) + "</td>";
  }

  private String buildParsingMethodCellHtml(SavedSubscription source) {
    return "<td>" + escape(String.valueOf(source.parsingMethod())) + "</td>";
  }

  private String buildWebsiteLinkHtml(WebSourceUri websiteUrl, String label) {

    String safeWebsite = escape(websiteUrl.toString());

    return "<a href=\""
        + safeWebsite
        + "\" target=\"_blank\" rel=\"noopener noreferrer\">"
        + label
        + "</a>";
  }

  private String buildEmptyRowHtml(Messages messages) {

    return "<tr>"
        + "<td colspan=\"3\" class=\"empty-row\">"
        + escape(messages.get("subscriptions.empty"))
        + "</td>"
        + "</tr>";
  }

  private String escape(String value) {
    return HtmlUtils.escape(value);
  }
}
