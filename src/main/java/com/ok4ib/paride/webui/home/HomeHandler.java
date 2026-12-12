package com.ok4ib.paride.webui.home;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.ok4ib.paride.model.entry.StoredWebEntry;
import com.ok4ib.paride.model.subscription.SubscriptionId;
import com.ok4ib.paride.service.EntriesService;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.webui.BaseHandler;
import com.ok4ib.paride.webui.LocaleResolver;
import com.sun.net.httpserver.HttpExchange;

public final class HomeHandler extends BaseHandler {

	private static final int PAGE_SIZE = 20;
	private final HomeRenderer homeRenderer;
    private final EntriesService entriesService;
    private final SubscriptionService subscriptionService;
    private final LocaleResolver localeResolver;

	public HomeHandler(
			EntriesService entriesService,
			SubscriptionService subscriptionService,
			LocaleResolver localeResolver,
			HomeRenderer homeRenderer
			) {

		this.entriesService = Objects.requireNonNull(entriesService, "entriesService cannot be null");
		this.subscriptionService = Objects.requireNonNull(subscriptionService, "subscriptionService cannot be null");
		this.localeResolver = Objects.requireNonNull(localeResolver, "localeResolver cannot be null");
		this.homeRenderer = Objects.requireNonNull(homeRenderer, "homeRenderer cannot be null");
	}

	@Override
	public void handle(HttpExchange exchange) throws Exception {
		
		if (!isMethodAllowed(exchange, "GET")) {
		    return;
		}

		Locale locale = resolveLocale(exchange, localeResolver);
		int page = parsePageParam(exchange.getRequestURI().getRawQuery());
		List<StoredWebEntry> unreadEntries = entriesService.loadUnreadPage(page, PAGE_SIZE);
		Map<SubscriptionId, String> subscriptionTitles = loadSubscriptionTitles(unreadEntries);

	    String html = homeRenderer.render(
	            unreadEntries,
	            subscriptionTitles,
	            locale
	    );

	    sendHtml(exchange, 200, html);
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
    
    private Map<SubscriptionId, String> loadSubscriptionTitles(
            List<StoredWebEntry> entries
    ) {
        Set<SubscriptionId> subscriptionIds = entries.stream()
                .map(StoredWebEntry::subscriptionId)
                .collect(Collectors.toSet());

        return subscriptionService.getSubscriptionTitles(subscriptionIds);
    }
}
