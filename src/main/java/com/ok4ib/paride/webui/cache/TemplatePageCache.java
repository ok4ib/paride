package com.ok4ib.paride.webui.cache;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.webui.BaseHandler;

public final class TemplatePageCache {
	private record TemplateKey(String pageName, Locale locale) {
	}

	private static final String TEMPLATES_DIR = "/templates/";
	private static final String TOPBAR_TEMPLATE = "topbar.html";
	private static final String TOPBAR_PLACEHOLDER = "{{topbar}}";

	private static final Map<TemplateKey, String> CACHE = new ConcurrentHashMap<>();
	private TemplatePageCache() {
	}

	public static String getPage(String pageName, Locale locale) {
		Objects.requireNonNull(locale, "locale cannot be null");
		Objects.requireNonNull(pageName, "pageName cannot be null");
		
	    String cleanFileName = validateTemplateFileName(pageName);
	    TemplateKey key = new TemplateKey(cleanFileName, locale);

		return CACHE.computeIfAbsent(key, _ -> loadLocalizedPage(cleanFileName, locale));
	}

	private static String validateTemplateFileName(String fileName) {
		Objects.requireNonNull(fileName, "fileName cannot be null");
		String trimmed = fileName.trim();
		if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
			throw new IllegalArgumentException("Invalid template file name: " + fileName);
		}
		return trimmed;
	}
	
	private static String loadLocalizedPage(String pageName, Locale locale) {
        Messages messages = new Messages(locale);
		String pageHtml = ResourceCache.getString(TEMPLATES_DIR + pageName);
		
        return localizePage(pageHtml, messages, locale);
    }
	
	private static String localizePage(String pageHtml, Messages messages, Locale locale) {
	    return pageHtml
	            .replace(TOPBAR_PLACEHOLDER, localizeTopbar(messages))
	            .replace("{{locale}}",
	                    BaseHandler.escapeHtml(locale.toLanguageTag()))
	            .replace("{{pageTitle}}",
	                    BaseHandler.escapeHtml(messages.get("home.title")))
	            .replace("{{pageHeading}}",
	                    BaseHandler.escapeHtml(messages.get("home.heading")));
	}
	
	private static String localizeTopbar(Messages messages) {
	    String topbarHtml = ResourceCache.getString(
	            TEMPLATES_DIR + TOPBAR_TEMPLATE
	    );

	    return topbarHtml
	            .replace("{{topbarNavigation}}",
	                    BaseHandler.escapeHtml(messages.get("topbar.navigation")))
	            .replace("{{topbarUnreadArticles}}",
	                    BaseHandler.escapeHtml(messages.get("topbar.unread.articles")))
	            .replace("{{topbarSubscriptions}}",
	                    BaseHandler.escapeHtml(messages.get("topbar.subscriptions")))
	            .replace("{{topbarSubscribe}}",
	                    BaseHandler.escapeHtml(messages.get("topbar.subscribe")));
	}
}