
package com.ok4ib.paride.webui;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.model.entry.StoredWebEntry;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.service.EntriesService;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.util.HtmlUtils;
import com.ok4ib.paride.webui.cache.LocalizedPageCache;
import com.sun.net.httpserver.HttpExchange;

public final class HomeHandler extends BaseHandler {

    private static final int PAGE_SIZE = 20;

    private static final DateTimeFormatter FALLBACK_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
                    .withZone(ZoneId.systemDefault());

    private final EntriesService entriesService;
    private final SubscriptionService subscriptionService;
    private final LocaleResolver localeResolver;

	public HomeHandler(
			EntriesService entriesService,
			SubscriptionService subscriptionService,
			LocaleResolver localeResolver
			) {

		this.entriesService = Objects.requireNonNull(entriesService, "entriesService cannot be null");
		this.subscriptionService = Objects.requireNonNull(
		        subscriptionService,
		        "subscriptionService cannot be null"
		);
		this.localeResolver = Objects.requireNonNull(localeResolver, "localeResolver cannot be null");
	}

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();

        if (!"GET".equalsIgnoreCase(method)) {
            exchange.getResponseHeaders().set("Allow", "GET");
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        String acceptLanguage = exchange.getRequestHeaders()
        		.getFirst("Accept-Language");
        
        Locale locale = localeResolver.resolve(acceptLanguage);
        Messages messages = new Messages(locale);

        int page = parsePageParam(
                exchange.getRequestURI().getRawQuery()
        );

        List<StoredWebEntry> unreadEntries =
                entriesService.loadUnreadPage(page, PAGE_SIZE);
        
        Map<Long, String> subscriptionTitles =
                subscriptionService.getAllSubscriptions()
                        .stream()
                        .collect(Collectors.toMap(
                                SavedSubscription::id,
                                subscription -> Objects.toString(subscription.title(), "")
                        ));

        String htmlTemplate = LocalizedPageCache.getPage("home.html", locale);
        String articleRowsHtml = renderArticleRows(unreadEntries, subscriptionTitles, messages);

        String finalHtml = htmlTemplate
                .replace("{{pageTitle}}", HtmlUtils.escape(messages.get("home.title")))
                .replace("{{pageHeading}}", HtmlUtils.escape(messages.get("home.heading")))
                .replace("{{articleRows}}", articleRowsHtml);

        sendHtml(exchange, 200, finalHtml);
    }

    private String renderArticleRows(
    		List<StoredWebEntry> entries,
    		Map<Long, String> subscriptionTitles,
    		Messages messages
    		) {
        if (entries == null || entries.isEmpty()) {
            return "<p class=\"empty-state\">"
            		+ HtmlUtils.escape(messages.get("home.empty"))
            		+ "</p>";
        }

        StringBuilder sb = new StringBuilder();

        for (StoredWebEntry entry : entries) {
            String title = resolveEntryTitle(entry);
            String safeTitle = HtmlUtils.escape(title);

            String link = entry.data().link() != null
                    ? entry.data().link().toString()
                    : null;

            String safeHref = isHttpUrl(link)
                    ? HtmlUtils.escape(link.trim())
                    : null;

            String sourceLabel = resolveSourceLabel(
                    entry.subscriptionId().value(),
                    subscriptionTitles
            );

            String relativeTime = formatRelativeTime(
                    entry.data().publishedAt(),
                    Instant.now()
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

    private String resolveEntryTitle(StoredWebEntry entry) {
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

        return "Articolo senza titolo";
    }

    private String resolveSourceLabel(
            long subscriptionId,
            Map<Long, String> subscriptionTitles) {
        String title = subscriptionTitles.get(subscriptionId);

        if (title != null && !title.isBlank()) {
            return title.trim();
        }

        return "Sorgente #" + subscriptionId;
    }

    private String formatRelativeTime(Instant publishedAt, Instant now) {
        if (publishedAt == null) {
            return "data sconosciuta";
        }

        Duration diff = Duration.between(publishedAt, now);

        if (diff.isNegative() || diff.toMinutes() < 1) {
            return "proprio ora";
        }

        long minutes = diff.toMinutes();

        if (minutes < 60) {
            return minutes == 1
                    ? "1 minuto fa"
                    : minutes + " minuti fa";
        }

        long hours = diff.toHours();

        if (hours < 24) {
            return hours == 1
                    ? "1 ora fa"
                    : hours + " ore fa";
        }

        long days = diff.toDays();

        if (days < 7) {
            return days == 1
                    ? "1 giorno fa"
                    : days + " giorni fa";
        }

        return FALLBACK_DATE_FORMATTER.format(publishedAt);
    }

    private boolean isHttpUrl(String url) {
        if (url == null) {
            return false;
        }

        String lower = url.trim().toLowerCase();

        return lower.startsWith("http://")
                || lower.startsWith("https://");
    }

    private int parsePageParam(String query) {
        if (query == null) {
            return 1;
        }

        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);

            if ("page".equals(pair[0]) && pair.length > 1) {
                try {
                    int p = Integer.parseInt(pair[1]);
                    return Math.max(1, p);
                } catch (NumberFormatException ignored) {
                    // Ignora valori non numerici
                }
            }
        }

        return 1;
    }
}
