package com.ok4ib.paride.webui;

import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.webui.cache.TemplatePageCache;

public final class SubscriptionsHandler extends BaseHandler {

    private final SubscriptionService subscriptionService;
    
    public SubscriptionsHandler(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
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

        handleGet(exchange);
    }
    
    private void handleGet(HttpExchange exchange) throws Exception{
        List<SavedSubscription> sources = subscriptionService.getAllSubscriptions();
        // Carica il template dedicato alla lista
        String template = TemplatePageCache.getPage("subscriptions.html");
        String finalHtml = template.replace("{{subscriptionsRows}}", buildRowsHtml(sources));

        sendHtml(exchange, 200, finalHtml);
    }

    private String buildRowsHtml(List<SavedSubscription> sources) {

        if (sources.isEmpty()) {
            return buildEmptyRowHtml();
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

        String safeName = escapeHtml(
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

        String safeId = escapeHtml(String.valueOf(source.id()));

        return "<td>" + safeId + "</td>";
    }
    
    private String buildParsingMethodCellHtml(SavedSubscription source) {

        String safeParsingMethod = escapeHtml(
                String.valueOf(source.parsingMethod())
        );

        return "<td>" + safeParsingMethod + "</td>";
    }
    
    private String buildWebsiteLinkHtml(WebSourceUri websiteUrl, String label) {

        String safeWebsite = escapeHtml(websiteUrl.toString());

        return "<a href=\"" + safeWebsite
                + "\" target=\"_blank\" rel=\"noopener noreferrer\">"
                + label
                + "</a>";
    }
    
    private String buildEmptyRowHtml() {

        return "<tr>"
                + "<td colspan=\"4\" class=\"empty-row\">"
                + "No subsription found"
                + "</td>"
                + "</tr>";
    }

}