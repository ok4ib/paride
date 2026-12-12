package com.ok4ib.paride.webui.home;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.model.entry.StoredWebEntry;
import com.ok4ib.paride.model.subscription.SubscriptionId;
import com.ok4ib.paride.util.HtmlUtils;
import com.ok4ib.paride.webui.cache.LocalizedPageCache;

public final class HomeRenderer {

    private static final DateTimeFormatter FALLBACK_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
                    .withZone(ZoneId.systemDefault());

    public String render(
            List<StoredWebEntry> entries,
            Map<SubscriptionId, String> subscriptionTitles,
            Locale locale) {

        Objects.requireNonNull(entries, "entries cannot be null");
        Objects.requireNonNull(subscriptionTitles, "subscriptionTitles cannot be null");
        Objects.requireNonNull(locale, "locale cannot be null");

        Messages messages = new Messages(locale);
        Instant now = Instant.now();

        String htmlTemplate = LocalizedPageCache.getPage("home.html", locale);
        String articleRowsHtml = renderArticleRows(
                entries,
                subscriptionTitles,
                messages,
                now
        );

        return htmlTemplate
                .replace("{{pageTitle}}", HtmlUtils.escape(messages.get("home.title")))
                .replace("{{pageHeading}}", HtmlUtils.escape(messages.get("home.heading")))
                .replace("{{articleRows}}", articleRowsHtml);
    }

    private String renderArticleRows(
            List<StoredWebEntry> entries,
            Map<SubscriptionId, String> subscriptionTitles,
            Messages messages,
            Instant now) {

        if (entries.isEmpty()) {
            return "<p class=\"empty-state\">"
                    + HtmlUtils.escape(messages.get("home.empty"))
                    + "</p>";
        }

        StringBuilder sb = new StringBuilder();

        for (StoredWebEntry entry : entries) {
            String title = resolveEntryTitle(entry, messages);
            String safeTitle = HtmlUtils.escape(title);

            String link = entry.data().link() != null
                    ? entry.data().link().toString()
                    : null;

            String safeHref = isHttpUrl(link)
                    ? HtmlUtils.escape(link.trim())
                    : null;

            String sourceLabel = resolveSourceLabel(
                    entry.subscriptionId(),
                    subscriptionTitles,
                    messages
            );

            String relativeTime = formatRelativeTime(
                    entry.data().publishedAt(),
                    now,
                    messages
            );

            String metaText = HtmlUtils.escape(
                    sourceLabel + " · " + relativeTime
            );

            sb.append("<article class=\"article-card\">");

            if (safeHref != null) {
                sb.append("<a class=\"inline-link\" href=\"")
                        .append(safeHref)
                        .append("\" target=\"_blank\" rel=\"noopener noreferrer\">")
                        .append(safeTitle)
                        .append("</a>");
            } else {
                sb.append("<span class=\"inline-link\">")
                        .append(safeTitle)
                        .append("</span>");
            }

            sb.append("<span class=\"article-meta\">")
                    .append(metaText)
                    .append("</span>");

            sb.append("</article>");
        }

        return sb.toString();
    }

    private String resolveEntryTitle(StoredWebEntry entry, Messages messages) {
        String title = entry.data().title();

        if (title != null && !title.isBlank()) {
            return title.trim();
        }

        String summary = entry.data().summary();

        if (summary != null && !summary.isBlank()) {
            return summary.trim();
        }

        String content = entry.data().content();

        if (content != null && !content.isBlank()) {
            return content.trim();
        }

        return messages.get("home.article.untitled");
    }

    private String resolveSourceLabel(
            SubscriptionId subscriptionId,
            Map<SubscriptionId, String> subscriptionTitles,
            Messages messages) {

        String title = subscriptionTitles.get(subscriptionId);

        if (title != null && !title.isBlank()) {
            return title.trim();
        }

        return messages.format("home.source.fallback", subscriptionId.value());
    }

    private String formatRelativeTime(
            Instant publishedAt,
            Instant now,
            Messages messages) {

        if (publishedAt == null) {
            return messages.get("home.date.unknown");
        }

        Duration diff = Duration.between(publishedAt, now);

        if (diff.isNegative() || diff.toMinutes() < 1) {
            return messages.get("home.time.justNow");
        }

        long minutes = diff.toMinutes();

        if (minutes < 60) {
            return minutes == 1
                    ? messages.format("home.time.minuteAgo", minutes)
                    : messages.format("home.time.minutesAgo", minutes);
        }

        long hours = diff.toHours();

        if (hours < 24) {
            return hours == 1
                    ? messages.format("home.time.hourAgo", hours)
                    : messages.format("home.time.hoursAgo", hours);
        }

        long days = diff.toDays();

        if (days < 7) {
            return days == 1
                    ? messages.format("home.time.dayAgo", days)
                    : messages.format("home.time.daysAgo", days);
        }

        return FALLBACK_DATE_FORMATTER.format(publishedAt);
    }

    private boolean isHttpUrl(String url) {
        if (url == null) {
            return false;
        }

        String lower = url.trim().toLowerCase(Locale.ROOT);

        return lower.startsWith("http://")
                || lower.startsWith("https://");
    }
}