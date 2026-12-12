package com.ok4ib.paride.webui;

import com.ok4ib.paride.io.SizeLimitedInputStream;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public abstract class BaseHandler implements SafeHttpHandler {
	private static final long MAX_REQUEST_BODY_SIZE = 64 * 1024; // 64 KiB

	protected static String extractFormParam(String body, String paramName) {
		if (body == null || body.isBlank() || paramName == null) {
			return null;
		}
		for (String pair : body.split("&")) {
			if (pair.isEmpty()) {
				continue;
			}
			String[] keyValue = pair.split("=", 2);
			String key = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
			if (paramName.equals(key)) {
				String rawVal = keyValue.length == 2 ? keyValue[1] : "";
				return URLDecoder.decode(rawVal, StandardCharsets.UTF_8);
			}
		}
		return null;
	}

	protected static String readBodyUtf8(HttpExchange exchange) throws IOException {
	    try (InputStream is = new SizeLimitedInputStream(
	            exchange.getRequestBody(), MAX_REQUEST_BODY_SIZE)) {
	        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
	    }
	}

	protected static void sendHtml(HttpExchange exchange, int statusCode, String html) throws IOException {
		byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
		exchange.sendResponseHeaders(statusCode, bytes.length);
		try (var os = exchange.getResponseBody()) {
			os.write(bytes);
		}
	}
	
	protected static String extractFormParamOrEmpty(String body, String paramName) {
	    String val = extractFormParam(body, paramName);
	    return val != null ? val : "";
	}
	
	protected static void sendRedirect(HttpExchange exchange, String location) throws IOException {
		exchange.getResponseHeaders().set("Location", location);
		exchange.sendResponseHeaders(303, -1);
		exchange.close();
	}
	
	protected static boolean isMethodAllowed(
	        HttpExchange exchange,
	        String... allowedMethods
	) throws IOException {
	    String requestMethod = exchange.getRequestMethod();

	    for (String allowedMethod : allowedMethods) {
	        if (allowedMethod.equalsIgnoreCase(requestMethod)) {
	            return true;
	        }
	    }

	    exchange.getResponseHeaders().set(
	            "Allow",
	            String.join(", ", allowedMethods)
	    );
	    exchange.sendResponseHeaders(405, -1);
	    exchange.close();

	    return false;
	}
	
	protected static Locale resolveLocale(
			HttpExchange exchange,
			LocaleResolver localeResolver) {
		String acceptLanguage = exchange.getRequestHeaders().getFirst("Accept-Language");

		return localeResolver.resolve(acceptLanguage);
	}
}
