package com.ok4ib.paride.parser.exceptions;

public class WebSourceParsingException extends RuntimeException {
	private static final long serialVersionUID = 1L;
	
	public WebSourceParsingException(final String message, final Throwable cause) {
        super(message, cause);
    }
    
    public WebSourceParsingException(final String message) {
        super(message);
    }
    public WebSourceParsingException(final Throwable cause) {
    	super(cause);
    }
}