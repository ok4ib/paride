package com.ok4ib.paride.parser.xml;

import java.util.List;
import java.util.Optional;
import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.ok4ib.paride.parser.ParsedXml;
import com.ok4ib.paride.parser.ParsingReport;
import com.ok4ib.paride.parser.atom.AtomParsingHandler;
import com.ok4ib.paride.parser.exceptions.UnknownSourceException;
import com.ok4ib.paride.parser.rss.RssParsingHandler;
import com.ok4ib.paride.parser.xml.namespace.NamespaceDeclaration;
import com.ok4ib.paride.parser.xml.namespace.NamespaceRegistry;

/**
 * SAX handler that detects the feed format from the root element (Atom or RSS), tracks namespace
 * declarations, and delegates parsing to the matching specialized handler.
 */
public final class UniversalHandler extends DefaultHandler {

  private XmlParsingHandler<?, ? extends ParsedXml> delegateHandler;
  private Locator locator;
  private final NamespaceRegistry namespaceRegistry = new NamespaceRegistry();

  /**
   * Stores the {@link Locator} provided by the SAX parser and forwards it to the delegate handler
   * if already initialized.
   *
   * @param locator object tracking position and identity within the XML document
   */
  @Override
  public void setDocumentLocator(Locator locator) {
    this.locator = locator;
    if (delegateHandler != null) {
      delegateHandler.setDocumentLocator(locator);
    }
  }

  /**
   * Records a namespace declaration for the next element.
   *
   * <p>SAX invokes this callback before the corresponding {@link #startElement} callback. The
   * declaration is applied when that callback is received.
   *
   * @param prefix namespace prefix, or an empty string for the default namespace
   * @param uri namespace URI
   */
  @Override
  public void startPrefixMapping(String prefix, String uri) throws SAXException {
    if (uri == null) {
      return;
    }

    namespaceRegistry.add(new NamespaceDeclaration(prefix, uri));
  }

  /**
   * Updates the namespace context, initializes the delegate handler from the root element on first
   * call, attaches the available {@link Locator}, and forwards the start event.
   *
   * <p>The namespace context is updated before forwarding the event so that namespace declarations
   * are available during element processing.
   *
   * @throws UnknownSourceException if the root element is not a supported feed format
   * @throws SAXException if another SAX parsing error occurs
   */
  @Override
  public void startElement(String uri, String localName, String qName, Attributes attributes)
      throws SAXException {

    namespaceRegistry.startElement();
    if (delegateHandler == null) {
      delegateHandler = handlerForRootElement(uri, localName);

      if (locator != null) {
        delegateHandler.setDocumentLocator(locator);
      }
    }

    delegateHandler.startElement(uri, localName, qName, attributes);
  }

  @Override
  public void characters(char[] ch, int start, int length) throws SAXException {
    if (delegateHandler != null) {
      delegateHandler.characters(ch, start, length);
    }
  }

  /**
   * Forwards the end event to the delegate handler and restores the previous namespace context.
   *
   * <p>The namespace context is restored after the delegate processes the closing element.
   *
   * @throws SAXException if a SAX parsing error occurs
   */
  @Override
  public void endElement(String uri, String localName, String qName) throws SAXException {
    if (delegateHandler != null) {
      delegateHandler.endElement(uri, localName, qName);
    }
    namespaceRegistry.endElement();
  }

  /**
   * Returns the {@link ParsedXml} built by the delegate handler.
   *
   * @return the parsed source, or {@code null} if no delegate handler has been initialized
   */
  public Optional<ParsedXml> getParsedXml() {
    return delegateHandler != null ? getParsedData(delegateHandler) : Optional.empty();
  }

  /**
   * Returns the parsing report produced by the delegate handler.
   *
   * @return an {@link Optional} containing the parsing report, or an empty optional if no delegate
   *     handler has been initialized
   */
  public Optional<ParsingReport> getParsingReport() {
    return Optional.ofNullable(delegateHandler)
        .map(XmlParsingHandler::getReport)
        .map(report ->
            new ParsingReport(
                report.detectedMethod(),
                report.incompleteDocument(),
                report.numberOfEntries(),
                getDeclaredNamespaces()));
  }

  /**
   * Returns all namespace declarations encountered in the document.
   *
   * @return an immutable list preserving declaration encounter order
   */
  public List<NamespaceDeclaration> getDeclaredNamespaces() {
    return namespaceRegistry.getDeclarationsHistory();
  }

  /**
   * Resolves the handler matching the document root element.
   *
   * @param uri root element namespace URI
   * @param localName root element local name
   * @return a new handler for Atom or RSS feeds
   * @throws UnknownSourceException if the namespace URI and local name pair is unsupported
   */
  private XmlParsingHandler<?, ? extends ParsedXml> handlerForRootElement(
      String uri, String localName) throws UnknownSourceException {
    if ("http://www.w3.org/2005/Atom".equals(uri) && "feed".equals(localName)) {
      return new AtomParsingHandler();
    }
    if ("".equals(uri) && "rss".equals(localName)) {
      return new RssParsingHandler();
    }
    throw new UnknownSourceException(
        "Unsupported root element <" + localName + "> with namespace '" + uri + "'",
        locator,
        localName,
        uri);
  }

  private Optional<ParsedXml> getParsedData(XmlParsingHandler<?, ? extends ParsedXml> handler) {
    return handler.getParsedData().map(data -> data);
  }
}
