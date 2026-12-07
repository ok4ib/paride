
package com.ok4ib.paride.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.MissingResourceException;

import org.junit.jupiter.api.Test;

class MessagesTest {

    @Test
    void shouldLoadItalianMessages() {
        Messages messages = new Messages(Locale.ITALIAN);

        assertEquals(
                "Nessun articolo non letto al momento.",
                messages.get("home.empty")
        );
    }

    @Test
    void shouldLoadEnglishMessages() {
        Messages messages = new Messages(Locale.ENGLISH);

        assertEquals(
                "No unread articles at the moment.",
                messages.get("home.empty")
        );
    }

    @Test
    void shouldFallbackToDefaultBundleWhenLocaleIsUnavailable() {
        Locale originalLocale = Locale.getDefault();

        try {
            Locale.setDefault(Locale.ROOT);

            Messages messages = new Messages(
                    Locale.forLanguageTag("fr-FR")
            );

            assertEquals(
                    "No unread articles at the moment.",
                    messages.get("home.empty")
            );
        } finally {
            Locale.setDefault(originalLocale);
        }
    }

    @Test
    void shouldThrowExceptionWhenKeyDoesNotExist() {
        Messages messages = new Messages(Locale.ITALIAN);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> messages.get("home.nonexistent")
        );

        assertTrue(exception.getMessage().contains("home.nonexistent"));
    }

    @Test
    void shouldFormatMessagesWithArguments() {
        Messages messages = new Messages(Locale.ITALIAN);

        assertEquals(
                "3 articoli",
                messages.format("subscription.articles.count", 3)
        );
    }
    
    @Test
    void shouldFallbackToDefaultBundleInsteadOfJvmDefaultLocale() {
        Locale originalLocale = Locale.getDefault();

        try {
            Locale.setDefault(Locale.ITALIAN);

            Messages messages = new Messages(
                    Locale.forLanguageTag("fr-FR")
            );

            assertEquals(
                    "No unread articles at the moment.",
                    messages.get("home.empty")
            );
        } finally {
            Locale.setDefault(originalLocale);
        }
    }
    
    @Test
    void shouldFallbackToParentBundleWhenKeyIsMissing() {
        Messages messages = new Messages(
                "i18n.test-messages",
                Locale.ITALIAN
        );

        assertEquals(
                "Default test message.",
                messages.get("fallback.test.key")
        );
    }
    
    @Test
    void shouldRejectNullLocale() {
        assertThrows(
                NullPointerException.class,
                () -> new Messages(null)
        );
    }
    
    @Test
    void shouldRejectNullKey() {
        Messages messages = new Messages(Locale.ITALIAN);

        assertThrows(
                NullPointerException.class,
                () -> messages.get(null)
        );
    }
    
    @Test
    void shouldFormatNumbersAccordingToLocale() {
        Messages messages = new Messages(
                "i18n.test-messages",
                Locale.ITALIAN
        );

        assertEquals(
                "1.234,56",
                messages.format("test.number.format", 1234.56)
        );
    }
    
    @Test
    void shouldThrowExceptionWhenBundleDoesNotExist() {
        assertThrows(
                MissingResourceException.class,
                () -> new Messages("i18n.nonexistent", Locale.ITALIAN)
        );
    }
    
    @Test
    void shouldFormatMessagesWithStringArguments() {
        Messages messages = new Messages("i18n.test-messages",Locale.ENGLISH);

        assertEquals(
                "Hello, Paride!",
                messages.format("test.string.format", "Paride")
        );
    }
    
    @Test
    void shouldFormatMessagesWithMultipleArguments() {
        Messages messages = new Messages("i18n.test-messages",Locale.ENGLISH);

        assertEquals(
                "Hello, Paride! You have 3 new messages.",
                messages.format("test.multiple.arguments", "Paride", 3)
        );
    }
    
    @Test
    void shouldThrowExceptionWhenFormattingMissingKey() {
        Messages messages = new Messages(Locale.ENGLISH);

        assertThrows(
                IllegalStateException.class,
                () -> messages.format("home.nonexistent", "Paride")
        );
    }
}
