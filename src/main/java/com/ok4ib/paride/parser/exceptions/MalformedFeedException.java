package com.ok4ib.paride.parser.exceptions;

public class MalformedFeedException extends WebSourceParsingException {

  private static final long serialVersionUID = 1L;

  public MalformedFeedException(String message) {
    super(message);
  }

  public MalformedFeedException(String message, Throwable cause) {
    super(message, cause);
  }
}
