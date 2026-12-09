
package com.ok4ib.paride.webui.cache;

import java.util.Locale;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.util.HtmlUtils;

final class LocalizedPageRenderer {

    private static final String TEMPLATES_DIR = "/templates/";
    private static final String TOPBAR_TEMPLATE = "topbar.html";
    private static final String TOPBAR_PLACEHOLDER = "{{topbar}}";

    private LocalizedPageRenderer() {
    }

    static String render(String pageName, Locale locale) {
        Messages messages = new Messages(locale);

        String pageHtml = ClasspathResourceCache.getString(
                TEMPLATES_DIR + pageName
        );

        return localizePage(pageHtml, messages, locale);
    }

    private static String localizePage(
            String pageHtml,
            Messages messages,
            Locale locale) {

        return pageHtml
                .replace(TOPBAR_PLACEHOLDER, renderTopbar(messages))
                .replace(
                        "{{locale}}",
                        HtmlUtils.escape(locale.toLanguageTag())
                );
    }

    private static String renderTopbar(Messages messages) {
        String topbarHtml = ClasspathResourceCache.getString(
                TEMPLATES_DIR + TOPBAR_TEMPLATE
        );

        return topbarHtml
                .replace(
                        "{{topbarNavigation}}",
                        HtmlUtils.escape(messages.get("topbar.navigation"))
                )
                .replace(
                        "{{topbarUnreadArticles}}",
                        HtmlUtils.escape(messages.get("topbar.unread.articles"))
                )
                .replace(
                        "{{topbarSubscriptions}}",
                        HtmlUtils.escape(messages.get("topbar.subscriptions"))
                )
                .replace(
                        "{{topbarSubscribe}}",
                        HtmlUtils.escape(messages.get("topbar.subscribe"))
                );
    }
}
