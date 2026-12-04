package com.ok4ib.paride.webui;

import java.util.List;

import com.sun.net.httpserver.HttpExchange;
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
            return "<tr><td colspan=\"4\" class=\"empty-row\">Nessuna fonte trovata</td></tr>";
        }
        
        StringBuilder builder = new StringBuilder();
        for (SavedSubscription source : sources) {
            String safeId = escapeHtml(String.valueOf(source.id()));
            String safeName = escapeHtml(source.title() != null ? source.title() : "-");
            String safeWebsite = escapeHtml(source.websiteUrl().toString());
            String safeParsingMethod = escapeHtml(String.valueOf(source.parsingMethod()));

            builder.append("<tr>")
                   .append("<td>").append(safeId).append("</td>")
                   .append("<td>")
                   .append("<a href=\"").append(safeWebsite).append("\" target=\"_blank\" rel=\"noopener noreferrer\">")
                   .append(safeName)
                   .append("</a>")
                   .append("</td>")
                   .append("<td>").append(safeParsingMethod).append("</td>")
                   .append("</tr>");
        }
        return builder.toString();
    }

}