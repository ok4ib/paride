package com.ok4ib.paride.parser;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import com.ok4ib.paride.io.InputStreamSizeExceededException;
import com.ok4ib.paride.io.SizeLimitedInputStream;
import com.ok4ib.paride.model.parsing.ParsingAttempt;
import com.ok4ib.paride.model.parsing.ParsingReport;
import com.ok4ib.paride.parser.exceptions.UnknownSourceException;
import com.ok4ib.paride.parser.exceptions.WebSourceSizeExceededException;
import com.ok4ib.paride.parser.exceptions.XmlSourceParsingException;
import com.ok4ib.paride.parser.handlers.UniversalHandler;

/**
 * A secure XML feed parser that transparently delegates processing to {@link UniversalHandler}
 * based on the feed's format (such as RSS or Atom).
 *
 * <p>This parser is strictly hardened against common XML-based vulnerabilities:
 *
 * <ul>
 *   <li><strong>XXE (XML External Entity) Injection:</strong> Disables DOCTYPE declarations and
 *       external general/parameter entities to prevent unauthorized local file access or SSRF.
 *   <li><strong>Denial of Service (DoS):</strong> Blocks recursive entity expansion attacks (e.g.,
 *       Billion Laughs) and applies secure processing limits via JAXP constants.
 * </ul>
 *
 * <p>It also provides built-in resilience against network interruptions or truncated streams by
 * supporting partial data recovery when a {@link SAXParseException} occurs mid-parsing.
 */
public class XmlSourceParser {

  private final SAXParserFactory factory;
  private final long maxInputSizeBytes;

  /** Default maximum allowed size for the feed input stream (5 MB). */
  private static final long DEFAULT_MAX_INPUT_SIZE_BYTES = 5 * 1024 * 1024;

  public XmlSourceParser() {
    this(DEFAULT_MAX_INPUT_SIZE_BYTES);
  }

  public XmlSourceParser(long maxInputSizeBytes) {
    this.maxInputSizeBytes = maxInputSizeBytes;
    this.factory = SAXParserFactory.newInstance();
    this.factory.setNamespaceAware(true);
    setSecureProcessing();
  }

  /**
   * Parses an XML feed source (RSS or Atom) from the provided input stream, delegating processing
   * to {@link UniversalHandler}.
   *
   * <p>This method enforces the configured maximum input size limit to prevent DoS and offers
   * graceful resilience: if the stream is truncated mid-parsing due to a network interruption, it
   * attempts a partial recovery and returns the entries successfully parsed up to that point.
   *
   * @param inputStream the input stream containing the XML feed data
   * @return the fully parsed {@link WebSource}, or a partially recovered source containing entries
   *     successfully read before a mid-stream truncation
   * @throws XmlSourceParsingException if the XML feed is structurally invalid, malformed, and
   *     cannot be even partially recovered
   * @throws WebSourceSizeExceededException if the input stream exceeds the maximum allowed byte
   *     size limit or an I/O error occurs
   */
  public ParsingAttempt parse(InputStream inputStream)
      throws XmlSourceParsingException, WebSourceSizeExceededException {
    UniversalHandler universalHandler = new UniversalHandler();

    try (SizeLimitedInputStream limitedStream =
        new SizeLimitedInputStream(inputStream, this.maxInputSizeBytes)) {

      runSaxParser(limitedStream, universalHandler);
      ParsedXml parsedXml =
          universalHandler
              .getParsedXml()
              .orElseThrow(
                  () -> new XmlSourceParsingException("XML document produced no feed source"));

      ParsingReport parsingReport =
          universalHandler
              .getParsingReport()
              .orElseThrow(
                  () -> new XmlSourceParsingException("XML parsing report is not available"));

      return new ParsingAttempt(parsedXml, parsingReport);

    } catch (UnknownSourceException e) {
      throw new XmlSourceParsingException(
          "Unsupported feed root element <"
              + e.getRootLocalName()
              + "> at line "
              + e.getLineNumber(),
          e);
    } catch (SAXParseException e) {
      return handleParsingError(e, universalHandler);
    } catch (InputStreamSizeExceededException e) {
      throw new WebSourceSizeExceededException(
          String.format(
              "Source stream exceeded the maximum allowed size limit. Allowed: %d bytes, Read: %d+ bytes",
              e.getMaxSize(), e.getBytesRead()),
          e);
    } catch (IOException e) {
      throw new XmlSourceParsingException(
          "Network or I/O error occurred while reading the feed stream", e);
    } catch (SAXException | ParserConfigurationException e) {
      throw new XmlSourceParsingException("Failed to initialize or execute XML parser", e);
    }
  }

  private void runSaxParser(InputStream stream, UniversalHandler handler)
      throws SAXException, IOException, ParserConfigurationException {
    SAXParser saxParser = factory.newSAXParser();
    saxParser.parse(stream, handler);
  }

  private ParsingAttempt handleParsingError(SAXParseException e, UniversalHandler universalHandler)
      throws XmlSourceParsingException {
    Optional<ParsedXml> parsedXml = universalHandler.getParsedXml();
    Optional<ParsingReport> parsingReport = universalHandler.getParsingReport();

    if (parsedXml.isPresent()
        && parsingReport.filter(report -> report.numberOfEntries() > 0).isPresent()) {
      return new ParsingAttempt(parsedXml.orElseThrow(), parsingReport.orElseThrow());
    }

    throw new XmlSourceParsingException("Unable to parse XML source: " + e.getMessage(), e);
  }

  private void setSecureProcessing() {
    try {
      this.factory.setFeature("http://xml.org/sax/features/namespace-prefixes", true);
      this.factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      this.factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
      this.factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
      this.factory.setFeature(
          "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
      this.factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);

    } catch (Exception e) {
      throw new IllegalStateException(
          "Impossibile configurare in modo sicuro la SAXParserFactory", e);
    }
  }
}
