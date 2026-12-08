package com.ok4ib.paride.webui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;

import org.junit.jupiter.api.Test;

class LocaleResolverTest {

    private final LocaleResolver resolver = new LocaleResolver();

    @Test
    void shouldResolveItalianLocale() {
        assertEquals(
                Locale.ITALIAN,
                resolver.resolve("it-IT,it;q=0.9")
        );
    }
    
    @Test
    void shouldResolveLocaleWithHighestSupportedPriority() {
        assertEquals(
                Locale.ITALIAN,
                resolver.resolve("da, en-gb;q=0.6, it;q=0.7")
        );
        assertEquals(
                Locale.ENGLISH,
                resolver.resolve("it;q=0.5,en;q=0.9")
        );
    }
    
    @Test
    void shouldResolveSupportedLocaleWhenUnsupportedLocaleHasHigherPriority() {
        assertEquals(
                Locale.ITALIAN,
                resolver.resolve("fr;q=0.9,it;q=0.8")
        );
    }
    
    @Test
    void shouldFallbackToDefaultLocaleWhenNoSupportedLocaleIsRequested() {
        assertEquals(
                Locale.ENGLISH,
                resolver.resolve("fr,de;q=0.9, da;q=0.8")
        );
    }
    
    @Test
    void shouldFallbackToDefaultLocaleWhenHeaderIsNull() {
        assertEquals(Locale.ENGLISH, resolver.resolve(null));
    }
    
    @Test
    void shouldFallbackToDefaultLocaleWhenHeaderIsBlank() {
        assertEquals(Locale.ENGLISH, resolver.resolve("   "));
        assertEquals(Locale.ENGLISH, resolver.resolve(""));
    }
    
    @Test
    void shouldFallbackToDefaultLocaleWhenHeaderIsMalformed() {
        assertEquals(
                Locale.ENGLISH,
                resolver.resolve("invalid_language_tag_!!!")
        );
    }
    
    @Test
    void shouldResolveDefaultLocaleWhenWildcardIsRequested() {
        assertEquals(Locale.ENGLISH, resolver.resolve("*"));
    }
    
    @Test
    void shouldNotResolveLocaleWithZeroQualityValue() {
        assertEquals(
                Locale.ITALIAN,
                resolver.resolve("en;q=0,it;q=0.8")
        );
    }
    
    @Test
    void shouldExcludeFallbackLocaleWhenSpecificVariantHasZeroQualityValue() {
        assertEquals(
                Locale.ITALIAN,
                resolver.resolve("it-IT;q=0,it;q=0.8")
        );
    }
    
    @Test
    void shouldNotMatchGenericLocaleWithRegionalPreference() {
        assertEquals(
                Locale.ENGLISH,
                resolver.resolve("en-US")
        );
    }
    
    @Test
    void shouldRepresentSupportedLocalesAsExpected() {
        assertEquals("en", Locale.ENGLISH.toLanguageTag());
        assertEquals("it", Locale.ITALIAN.toLanguageTag());
    }
}
