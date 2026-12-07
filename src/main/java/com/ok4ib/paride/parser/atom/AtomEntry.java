package com.ok4ib.paride.parser.atom;

import java.util.List;

/**
 * Represents an entry parsed from an Atom feed.
 *
 * <p>
 * Stores the entry's title, links, publication and update timestamps, summary,
 * and content as extracted from the Atom document.
 * </p>
 *
 * @apiNote This record does not preserve the {@code type} attributes of
 *          {@code <summary>} and {@code <content>}. Consequently, it cannot
 *          distinguish between plain text, HTML, XHTML, or other supported
 *          content types.
 *
 * @param title      the entry title, or {@code null} if not present
 * @param links      the links associated with the entry
 * @param published  the publication date as specified in the Atom document, or
 *                   {@code null} if not present
 * @param updated    the last update date as specified in the Atom document, or
 *                   {@code null} if not present
 * @param summary    the entry summary, or {@code null} if not present
 * @param content    the entry content, or {@code null} if not present
 * @param contentSrc the external content reference specified by the {@code src}
 *                   attribute of {@code <content>}, or {@code null} if not
 *                   present
 */
public record AtomEntry(
        String title,
        List<AtomLink> links,
        String published,
        String updated,
        String summary,
        String content,
        String contentSrc
) {
	
	/**
     * Creates an Atom entry with an immutable copy of the supplied links.
     *
     * @throws NullPointerException if {@code links} is {@code null}
     */
    public AtomEntry {
        links = List.copyOf(links);
    }
}
