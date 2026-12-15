package com.ok4ib.paride.parser.handlers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.ok4ib.paride.model.parsing.NamespaceDeclaration;
import com.ok4ib.paride.model.parsing.ParsingReport;
import com.ok4ib.paride.parser.ParsedXml;
import com.ok4ib.paride.parser.exceptions.UnknownSourceException;

/**
 * SAX handler that detects the feed format from the root element (Atom or RSS) and delegates
 * parsing to the matching specialized handler.
 */
public final class UniversalHandler extends DefaultHandler {

  private XmlParsingHandler<?, ? extends ParsedXml> delegateHandler;
  private Locator locator;
  private final List<NamespaceDeclaration> declaredNamespaces = new ArrayList<>();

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
   * SAX guarantees that all {@code startPrefixMapping()} callbacks for an element occur before its
   * corresponding {@code startElement()} callback. However, the order of multiple namespace mapping
   * callbacks is not guaranteed.
   */
  @Override
  public void startPrefixMapping(String prefix, String uri) throws SAXException {
    if (uri == null || uri.isBlank()) {
      return;
    }

    declaredNamespaces.add(new NamespaceDeclaration(prefix, uri));
  }

  /** Returns the distinct namespace URIs declared in the document. */
  public List<NamespaceDeclaration> getDeclaredNamespaces() {
    return List.copyOf(declaredNamespaces);
  }

  /**
   * Initializes the delegate handler from the root element on first call, attaches the available
   * {@link Locator}, and forwards the start event.
   *
   * @throws UnknownSourceException if the root element is not a supported feed format
   * @throws SAXException if another SAX parsing error occurs
   */
  @Override
  public void startElement(String uri, String localName, String qName, Attributes attributes)
      throws SAXException {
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

  @Override
  public void endElement(String uri, String localName, String qName) throws SAXException {
    if (delegateHandler != null) {
      delegateHandler.endElement(uri, localName, qName);
    }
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
   * @return the {@link ParsingReport}, or {@code null} if no delegate handler has been initialized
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
