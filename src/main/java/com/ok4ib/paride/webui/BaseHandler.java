package com.ok4ib.paride.webui;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public abstract class BaseHandler implements SafeHttpHandler {

	public static String escapeHtml(String input) {
		if (input == null || input.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(input.length());
		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			switch (c) {
				case '&' -> sb.append("&amp;");
				case '<' -> sb.append("&lt;");
				case '>' -> sb.append("&gt;");
				case '"' -> sb.append("&quot;");
				case '\'' -> sb.append("&#39;");
				default -> sb.append(c);
			}
		}
		return sb.toString();
	}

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
		try (InputStream is = exchange.getRequestBody()) {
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
	
	protected static String loadResourceUtf8(String resourcePath) {
		try (InputStream is = SubscribeHandler.class.getResourceAsStream(resourcePath)) {
			if (is == null) {
				throw new IllegalStateException("Risorsa non trovata nel classpath: " + resourcePath);
			}
			return new String(is.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException("Errore durante il caricamento di " + resourcePath, e);
		}
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
}