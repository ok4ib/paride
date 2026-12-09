
package com.ok4ib.paride.webui.cache;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class LocalizedPageCache {

    private record PageKey(String pageName, Locale locale) {
    }

    private static final Map<PageKey, String> CACHE =
            new ConcurrentHashMap<>();

    private LocalizedPageCache() {
    }

    public static String getPage(String pageName, Locale locale) {
        Objects.requireNonNull(pageName, "pageName cannot be null");
        Objects.requireNonNull(locale, "locale cannot be null");

        String validatedPageName = validatePageName(pageName);
        PageKey key = new PageKey(validatedPageName, locale);

        return CACHE.computeIfAbsent(
                key,
                _ -> LocalizedPageRenderer.render(validatedPageName, locale)
        );
    }

    private static String validatePageName(String pageName) {
        String trimmed = pageName.trim();

        if (trimmed.isEmpty()
                || trimmed.contains("..")
                || trimmed.contains("/")
                || trimmed.contains("\\")) {
            throw new IllegalArgumentException(
                    "Invalid page name: " + pageName
            );
        }

        return trimmed;
    }

    static void clear() {
        CACHE.clear();
    }
}
