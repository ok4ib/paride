
package com.ok4ib.paride.fingerprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.entry.EntryData;

class EntryFingerprintServiceTest {

    private EntryFingerprintService service;

    @BeforeEach
    void setUp() {
        service = new EntryFingerprintService();
    }

    @Test
    void sameEntryShouldProduceSameFingerprint() {
        EntryData first = new EntryData(
                "Titolo",
                WebSourceUri.parse("https://example.com/article"),
                "Sommario",
                "Contenuto",
                null,
                Instant.parse("2026-12-01T10:00:00Z")
        );

        EntryData second = new EntryData(
                "Titolo",
                WebSourceUri.parse("https://example.com/article"),
                "Sommario",
                "Contenuto",
                null,
                Instant.parse("2026-12-01T10:00:00Z")
        );

        assertEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }

    @Test
    void differentTitleShouldProduceDifferentFingerprint() {
        EntryData first = new EntryData(
                "Primo titolo", null, null, null, null, null
        );

        EntryData second = new EntryData(
                "Secondo titolo", null, null, null, null, null
        );

        assertNotEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }

    @Test
    void whitespaceDifferencesShouldNotChangeFingerprint() {
        EntryData first = new EntryData(
                "Titolo dell'articolo",
                null,
                "Un breve sommario",
                "Contenuto dell'articolo",
                null,
                null
        );

        EntryData second = new EntryData(
                "  Titolo   dell'articolo  ",
                null,
                "Un\nbreve\t sommario",
                " Contenuto   dell'articolo ",
                null,
                null
        );

        assertEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }

    @Test
    void trackingParametersShouldNotChangeFingerprint() {
        EntryData first = new EntryData(
                "Articolo",
                WebSourceUri.parse(
                        "https://example.com/article?utm_source=newsletter&id=42"
                ),
                null, null, null, null
        );

        EntryData second = new EntryData(
                "Articolo",
                WebSourceUri.parse(
                        "https://example.com/article?id=42&utm_medium=email"
                ),
                null, null, null, null
        );

        assertEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }

    @Test
    void differentContentSrcShouldProduceDifferentFingerprint() {
        EntryData first = new EntryData(
                "Articolo", null, null, null,
                "https://example.com/content-a", null
        );

        EntryData second = new EntryData(
                "Articolo", null, null, null,
                "https://example.com/content-b", null
        );

        assertNotEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }

    @Test
    void differentPublicationDatesShouldProduceDifferentFingerprint() {
        EntryData first = new EntryData(
                "Articolo", null, null, null, null,
                Instant.parse("2026-12-01T10:00:00Z")
        );

        EntryData second = new EntryData(
                "Articolo", null, null, null, null,
                Instant.parse("2026-12-02T10:00:00Z")
        );

        assertNotEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }

    @Test
    void fieldBoundariesShouldBePreserved() {
        EntryData first = new EntryData(
                "ab", null, "c", null, null, null
        );

        EntryData second = new EntryData(
                "a", null, "bc", null, null, null
        );

        assertNotEquals(
                service.calculate(first),
                service.calculate(second)
        );
    }
}
