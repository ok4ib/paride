package com.ok4ib.paride.webui;

import java.util.List;
import java.util.Locale;

/**
 * Resolves the application locale from an HTTP Accept-Language header.
 *
 * <p>
 * Language matching follows the Basic Filtering scheme defined in RFC 4647,
 * Section 3.3.1. Only supported locales that match an acceptable language range
 * are considered.
 * </p>
 *
 * <p>
 * Language ranges are evaluated according to their quality values (q-values),
 * as defined in RFC 9110, Section 12.5.4. Ranges with a quality value of zero
 * are treated as unacceptable.
 * </p>
 *
 * <p>
 * Basic Filtering performs prefix matching in one direction: a language range
 * matches a language tag when it is equal to the tag (ignoring case), or is one
 * of its complete subtags prefixes. A prefix must be followed by a hyphen
 * ({@code -}) in the tag.
 * </p>
 *
 * <p>
 * If the header is absent, blank, malformed, or does not match any supported
 * locale, the default locale is returned.
 * </p>
 *
 * @see <a href="https://www.rfc-editor.org/rfc/rfc9110#section-12.5.4"> RFC
 *      9110, Section 12.5.4 — Accept-Language</a>
 * @see <a href="https://www.rfc-editor.org/rfc/rfc4647#section-3.3.1"> RFC
 *      4647, Section 3.3.1 — Basic Filtering</a>
 */
public final class LocaleResolver {

    private static final List<Locale> SUPPORTED_LOCALES = List.of(
            Locale.ENGLISH,
            Locale.ITALIAN
    );

    private static final Locale DEFAULT_LOCALE = Locale.ENGLISH;

    /**
     * Resolves the best matching supported locale from an HTTP
     * {@code Accept-Language} header using the Basic Filtering scheme
     * defined in RFC 4647, Section 3.3.1.
     *
     * @param acceptLanguage the value of the HTTP {@code Accept-Language}
     *                       header, or {@code null} if the header is absent
     * @return the first matching supported locale, or the default locale
     *         if no match can be found
     */
    public Locale resolve(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return DEFAULT_LOCALE;
        }

        try {
            List<Locale.LanguageRange> languageRanges =
                    Locale.LanguageRange.parse(acceptLanguage);

            List<Locale.LanguageRange> acceptableRanges = languageRanges.stream()
                    .filter(range -> range.getWeight() > 0)
                    .toList();

            List<Locale.LanguageRange> excludedRanges = languageRanges.stream()
                    .filter(range -> range.getWeight() == 0)
                    .toList();

            List<Locale> matchingLocales = Locale.filter(
                    acceptableRanges,
                    SUPPORTED_LOCALES,
                    Locale.FilteringMode.REJECT_EXTENDED_RANGES
            );
            
            List<Locale> excludedLocales = Locale.filter(
                    excludedRanges,
                    SUPPORTED_LOCALES,
                    Locale.FilteringMode.REJECT_EXTENDED_RANGES
            );

            Locale result = matchingLocales.stream()
                    .filter(locale -> !excludedLocales.contains(locale))
                    .findFirst()
                    .orElse(DEFAULT_LOCALE);

            return result;

        } catch (IllegalArgumentException e) {
            return DEFAULT_LOCALE;
        }
    }
}
