package com.ok4ib.paride.parser.exceptions;

import org.xml.sax.Locator;
import org.xml.sax.SAXParseException;

public class UnknownSourceException extends SAXParseException {

    private static final long serialVersionUID = 1L;

    private final String rootLocalName;
    private final String rootNamespaceUri;

    public UnknownSourceException(String message, Locator locator, String rootLocalName, String rootNamespaceUri) {
        super(message, locator);
        this.rootLocalName = rootLocalName;
        this.rootNamespaceUri = rootNamespaceUri;
    }

    public String getRootLocalName() {
        return rootLocalName;
    }

    public String getRootNamespaceUri() {
        return rootNamespaceUri;
    }
}