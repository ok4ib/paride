package com.ok4ib.paride.parser.atom;

import java.util.List;
import java.util.Optional;
import org.xml.sax.Attributes;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.parser.ParsingReport;
import com.ok4ib.paride.parser.atom.model.AtomEntryBuilder;
import com.ok4ib.paride.parser.atom.model.AtomFeed;
import com.ok4ib.paride.parser.atom.model.AtomFeedBuilder;
import com.ok4ib.paride.parser.atom.model.AtomLink;
import com.ok4ib.paride.parser.xml.XmlParsingHandler;

/**
 * SAX handler responsible for parsing Atom 1.0 feeds.
 *
 * <p>This handler processes an Atom XML document and builds an {@link AtomFeed} using {@link
 * AtomFeedBuilder} and {@link AtomEntryBuilder}. It recognizes elements belonging to the official
 * Atom 1.0 namespace and ignores elements outside the supported structure or namespace.
 *
 * <p>The handler currently extracts feed titles and links, as well as entry titles, links,
 * publication dates, update dates, summaries and content. Entry and feed links are represented by
 * {@link AtomLink} instances.
 *
 * <p>Atom content is retained as a string containing the character data collected by the SAX
 * parser, without preserving the original XML element structure. The optional {@code src} attribute
 * is stored separately from inline content.
 *
 * <p>Entries are added to the feed only when their closing element is encountered. This allows
 * completed entries to be retained when parsing is interrupted by malformed or truncated XML.
 *
 * <p>This class is not thread-safe and is intended for use by a single SAX parsing operation.
 *
 * @see XmlParsingHandler
 * @see AtomFeed
 * @see AtomLink
 * @see AtomEntryBuilder
 */
public final class AtomParsingHandler
    extends XmlParsingHandler<AtomParsingHandler.AtomElement, AtomFeed> {

  /** Official namespace URI used by Atom 1.0 documents. */
  private static final String ATOM_NAMESPACE = "http://www.w3.org/2005/Atom";

  /**
   * Identifies the Atom elements recognized by this handler.
   *
   * <p>Elements not explicitly supported are represented by {@link #OTHER}.
   */
  enum AtomElement {
    FEED,
    FEED_TITLE,
    FEED_LINK,
    FEED_ENTRY,
    FEED_ENTRY_TITLE,
    FEED_ENTRY_LINK,
    FEED_ENTRY_PUBLISHED,
    FEED_ENTRY_UPDATED,
    FEED_ENTRY_SUMMARY,
    FEED_ENTRY_CONTENT,
    OTHER
  }

  /** Builder used to construct the parsed Atom feed. */
  private AtomFeedBuilder feedBuilder;

  /** Builder used while parsing the current Atom entry. */
  private AtomEntryBuilder entryBuilder;

  /**
   * Indicates whether the parsing result may represent a partial document.
   *
   * <p>Initialized to {@code true} and set to {@code false} when the closing Atom feed element is
   * successfully processed.
   */
  private boolean incompleteDocument = true;

  /**
   * Handles attributes of Atom elements when they are encountered.
   *
   * <p>In particular, for an Atom {@code content} element, the optional {@code src} attribute is
   * stored separately from its inline content. The declared content type is not interpreted.
   *
   * @param uri the namespace URI of the element
   * @param localName the local name of the element
   * @param qName the qualified name of the element
   * @param element the resolved Atom element
   * @param parent the parent element
   * @param attributes the attributes of the element
   */
  @Override
  protected void onElementStart(
      String uri,
      String localName,
      String qName,
      AtomElement element,
      AtomElement parent,
      Attributes attributes) { // Verifichiamo che l'elemento appartenga al namespace Atom
    if (!ATOM_NAMESPACE.equals(uri)) {
      return;
    }

    switch (element) {
      case FEED -> this.feedBuilder = new AtomFeedBuilder();
      case FEED_ENTRY -> this.entryBuilder = new AtomEntryBuilder();

      case FEED_LINK -> {
        if (feedBuilder != null) {
          feedBuilder.addLink(createAtomLink(attributes));
        }
      }
      case FEED_ENTRY_LINK -> {
        if (entryBuilder != null) {
          entryBuilder.addLink(createAtomLink(attributes));
        }
      }

      case FEED_ENTRY_CONTENT -> {
        if (entryBuilder != null) {
          String src = attributes.getValue("src");

          if (src != null && !src.isBlank()) {
            entryBuilder.contentSrc(src.strip());
          }
        }
      }

      default -> {}
    }
  }

  /**
   * Resolves an XML element to its corresponding Atom element identifier.
   *
   * <p>Recognition is based on both the namespace URI and the parent element, allowing the handler
   * to distinguish elements with identical local names in different positions of the document.
   *
   * <p>Elements outside the Atom namespace or outside the supported document structure are
   * classified as {@link AtomElement#OTHER}.
   *
   * @param uri the namespace URI of the element
   * @param localName the local name of the element
   * @param parent the resolved parent element, or {@code null} for the root
   * @return the corresponding {@link AtomElement}
   */
  @Override
  protected AtomElement resolveElement(String uri, String localName, AtomElement parent) {
    // Se il namespace non coincide con Atom, lo trattiamo come esterno/OTHER
    if (!ATOM_NAMESPACE.equals(uri)) {
      return AtomElement.OTHER;
    }

    return switch (localName) {
      case "feed" -> parent == null ? AtomElement.FEED : AtomElement.OTHER;

      case "entry" -> parent == AtomElement.FEED ? AtomElement.FEED_ENTRY : AtomElement.OTHER;

      case "title" ->
          switch (parent) {
            case FEED -> AtomElement.FEED_TITLE;
            case FEED_ENTRY -> AtomElement.FEED_ENTRY_TITLE;
            default -> AtomElement.OTHER;
          };

      case "link" ->
          switch (parent) {
            case FEED -> AtomElement.FEED_LINK;
            case FEED_ENTRY -> AtomElement.FEED_ENTRY_LINK;
            default -> AtomElement.OTHER;
          };

      case "published" ->
          parent == AtomElement.FEED_ENTRY ? AtomElement.FEED_ENTRY_PUBLISHED : AtomElement.OTHER;

      case "updated" ->
          parent == AtomElement.FEED_ENTRY ? AtomElement.FEED_ENTRY_UPDATED : AtomElement.OTHER;

      case "summary" ->
          parent == AtomElement.FEED_ENTRY ? AtomElement.FEED_ENTRY_SUMMARY : AtomElement.OTHER;

      case "content" ->
          parent == AtomElement.FEED_ENTRY ? AtomElement.FEED_ENTRY_CONTENT : AtomElement.OTHER;

      default -> AtomElement.OTHER;
    };
  }

  /**
   * Processes a recognized Atom element after its closing tag is encountered.
   *
   * <p>Transfers extracted values to the active feed or entry builder. When an entry closes, the
   * completed entry is added to the feed.
   *
   * <p>When the feed element closes, partial recovery is marked as unsuccessful, indicating that
   * the document reached its expected closing element.
   *
   * @param element the element being closed
   * @param parent the resolved parent element
   * @param value the accumulated text content of the element
   */
  @Override
  protected void processClosingElement(AtomElement element, AtomElement parent, String value) {
    switch (element) {
      case FEED_TITLE -> {
        if (feedBuilder != null) {
          feedBuilder.title(value);
        }
      }
      case FEED_ENTRY_TITLE -> {
        if (entryBuilder != null) {
          entryBuilder.title(value);
        }
      }
      case FEED_ENTRY_SUMMARY -> {
        if (entryBuilder != null) {
          entryBuilder.summary(value);
        }
      }

      case FEED_ENTRY_PUBLISHED -> {
        if (entryBuilder != null) {
          entryBuilder.published(value);
        }
      }

      case FEED_ENTRY_UPDATED -> {
        if (entryBuilder != null) {
          entryBuilder.updated(value);
        }
      }

      case FEED_ENTRY_CONTENT -> {
        if (entryBuilder != null) {
          entryBuilder.content(value);
        }
      }

      case FEED_ENTRY -> {
        if (feedBuilder != null && entryBuilder != null) {
          feedBuilder.addEntry(entryBuilder.build());
        }
        entryBuilder = null;
      }

      case FEED -> incompleteDocument = false;
      default -> {}
    }
  }

  /**
   * Returns the parsed Atom feed, if a feed builder has been initialized.
   *
   * <p>The returned feed is built from the data collected during parsing. An empty result indicates
   * that no Atom feed root element was recognized.
   *
   * @return an {@link Optional} containing the parsed {@link AtomFeed}, or empty if no feed was
   *     recognized
   */
  @Override
  public Optional<AtomFeed> getParsedData() {
    if (feedBuilder == null) {
      return Optional.empty();
    }

    return Optional.of(feedBuilder.build());
  }

  /**
   * Returns a report describing the outcome of the Atom parsing operation.
   *
   * <p>The report includes the parsing method, whether the document was recovered partially, and
   * the number of completed entries extracted from the feed.
   *
   * @return a {@link ParsingReport} containing the parsing outcome
   */
  @Override
  public ParsingReport getReport() {
    int entryCount = getParsedData().map(feed -> feed.entries().size()).orElse(0);
    return new ParsingReport(ParsingMethod.ATOM, incompleteDocument, entryCount, List.of());
  }

  /**
   * Creates an {@link AtomLink} from the attributes of an Atom link element.
   *
   * <p>Extracts the link's target URI, relation type, media type and language information.
   * Attribute values are preserved as provided by the SAX parser.
   *
   * @param attributes the attributes of the Atom link element
   * @return an {@link AtomLink} containing the extracted link information
   */
  private AtomLink createAtomLink(Attributes attributes) {
    return new AtomLink(
        attributes.getValue("href"),
        attributes.getValue("rel"),
        attributes.getValue("type"),
        attributes.getValue("hreflang"));
  }
}
