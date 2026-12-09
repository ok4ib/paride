package com.ok4ib.paride.webui;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.sun.net.httpserver.HttpExchange;
import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.util.HtmlUtils;
import com.ok4ib.paride.webui.cache.LocalizedPageCache;

public final class SubscriptionsHandler extends BaseHandler {

    private final SubscriptionService subscriptionService;
    private final LocaleResolver localeResolver;

    public SubscriptionsHandler(
            SubscriptionService subscriptionService,
            LocaleResolver localeResolver
    ) {
        this.subscriptionService = Objects.requireNonNull(subscriptionService);
        this.localeResolver = Objects.requireNonNull(localeResolver);
    }

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();

        // Accetta SOLO richieste GET
        if (!"GET".equalsIgnoreCase(method)) {
            exchange.getResponseHeaders().set("Allow", "GET");
            exchange.sendResponseHeaders(405, -1);
            return;
        }

		String acceptLanguage = exchange.getRequestHeaders().getFirst("Accept-Language");
        Locale locale = localeResolver.resolve(acceptLanguage);
        String html = handleGet(locale);
        sendHtml(exchange, 200, html);
    }
    
    private String handleGet(Locale locale) throws Exception{
        List<SavedSubscription> sources = subscriptionService.getAllSubscriptions();
        Messages messages = new Messages(locale);
        String html = LocalizedPageCache.getPage("subscriptions.html", locale)
                .replace("{{pageTitle}}", HtmlUtils.escape(messages.get("subscriptions.title")))
                .replace("{{pageHeading}}", HtmlUtils.escape(messages.get("subscriptions.heading")))
                .replace("{{subscriptionsRows}}", buildRowsHtml(sources, messages))
                .replace("{{tableId}}", HtmlUtils.escape(messages.get("subscriptions.table.id")))
                .replace("{{tableWebsite}}", HtmlUtils.escape(messages.get("subscriptions.table.website")))
                .replace("{{tableParsingMethod}}", HtmlUtils.escape(messages.get("subscriptions.table.parsingMethod")));
        return html;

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

        String safeName = HtmlUtils.escape(
                source.title() != null ? source.title() : "-"
        );

        if (source.websiteUrl() == null) {
            return "<td>" + safeName + "</td>";
        }

        return "<td>"
                + buildWebsiteLinkHtml(source.websiteUrl(), safeName)
                + "</td>";
    }
    
    private String buildIdCellHtml(SavedSubscription source) {

        String safeId = HtmlUtils.escape(String.valueOf(source.id()));

        return "<td>" + safeId + "</td>";
    }
    
    private String buildParsingMethodCellHtml(SavedSubscription source) {

        String safeParsingMethod = HtmlUtils.escape(
                String.valueOf(source.parsingMethod())
        );

        return "<td>" + safeParsingMethod + "</td>";
    }
    
    private String buildWebsiteLinkHtml(WebSourceUri websiteUrl, String label) {

        String safeWebsite = HtmlUtils.escape(websiteUrl.toString());

        return "<a href=\"" + safeWebsite
                + "\" target=\"_blank\" rel=\"noopener noreferrer\">"
                + label
                + "</a>";
    }
    
    private String buildEmptyRowHtml(Messages messages) {

        return "<tr>"
                + "<td colspan=\"3\" class=\"empty-row\">"
                + HtmlUtils.escape(messages.get("subscriptions.empty"))
                + "</td>"
                + "</tr>";
    }

}