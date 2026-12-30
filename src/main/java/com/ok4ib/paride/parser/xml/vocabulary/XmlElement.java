package com.ok4ib.paride.parser.xml.vocabulary;

/**
 * Represents the name of an XML element identified by its namespace URI and local name.
 *
 * <p>An {@code XmlElement} describes an XML vocabulary element independently of its position or
 * semantic role within a document. It does not represent a feed element, such as a channel or an
 * entry, nor does it describe the element's content or attributes.
 *
 * <p>Element identity is determined by the combination of namespace URI and local name. The
 * namespace prefix used in an XML document is not part of this identity.
 */
public interface XmlElement {

  /**
   * Returns the namespace URI identifying the XML vocabulary to which this element belongs.
   *
   * @return the namespace URI, or an empty string if the element has no namespace
   */
  String namespaceUri();

  /**
   * Returns the local name of the XML element.
   *
   * @return the local name
   */
  String localName();
}
