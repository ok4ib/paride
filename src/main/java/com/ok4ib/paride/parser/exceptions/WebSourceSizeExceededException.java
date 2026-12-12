package com.ok4ib.paride.parser.exceptions;

public class WebSourceSizeExceededException extends WebSourceParsingException {

  private static final long serialVersionUID = 1L;

  public WebSourceSizeExceededException(String message, Throwable cause) {
    super(message, cause);
  }
}
