package com.ok4ib.paride.parser.handlers;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.ok4ib.paride.model.parsing.ParsingReport;

/**
 * Base SAX handler for parsing XML-based web feed sources.
 *
 * <p>
 * Provides common functionality for processing feed elements, accumulating
 * their text content, and tracking their hierarchy.
 * </p>
 *
 * @param <E> the type used to identify feed elements
 */
public abstract class XmlParsingHandler<E, R> extends DefaultHandler {

	public enum FeedDateFormat {
		RFC_1123,
		ISO_8601
	}
	
	private static class Frame<E> {

		private final E element;
		private final StringBuilder text = new StringBuilder();

		private Frame(E element) {
			this.element = element;
		}
	}

	private final Deque<Frame<E>> stack = new ArrayDeque<>();

	protected abstract E resolveElement(String uri, String localName, E parent);

	protected abstract void processClosingElement(E element, E parent, String value);

	/**
	 * Optional hook called when an element starts, allowing subclasses to inspect
	 * attributes on the fly or initialize element state.
	 *
	 * @param uri        the namespace URI, or the empty string if none
	 * @param element    the identifier of the current element
	 * @param parent     the identifier of its parent element, or {@code null} if
	 *                   absent
	 * @param attributes the XML attributes associated with the element
	 */
	protected void onElementStart(
	        String uri,
	        String localName,
	        String qName,
	        E element,
	        E parent,
	        Attributes attributes) {
	    // Default implementation does nothing.
	}

	/**
	 * Returns the parsing result built so far, supporting partial recovery
	 * even if parsing gets interrupted.
	 *
	 * @return the current parsing result, or null if uninitialized
	 */
	public abstract Optional<R> getParsedData();

	public abstract ParsingReport getReport();

	@Override
	public void startElement(String uri, String localName, String qName, Attributes attributes) throws SAXException {

		E parent = stack.isEmpty() ? null : stack.peek().element;

		E element = resolveElement(uri, localName, parent);

		stack.push(new Frame<>(element));
		onElementStart(uri, localName, qName, element, parent, attributes);
	}

	@Override
	public void characters(char[] ch, int start, int length) throws SAXException {

		if (!stack.isEmpty()) {
			stack.peek().text.append(ch, start, length);
		}
	}

	@Override
	public void endElement(String uri, String localName, String qName) throws SAXException {

		if (stack.isEmpty()) {
			throw new SAXException("Unexpected closing element: " + localName);
		}

		Frame<E> frame = stack.pop();

		E parent = stack.isEmpty() ? null : stack.peek().element;

		String value = frame.text.toString().trim();

		processClosingElement(frame.element, parent, value);

		if (!stack.isEmpty()) {
			stack.peek().text.append(frame.text);
		}
	}
}