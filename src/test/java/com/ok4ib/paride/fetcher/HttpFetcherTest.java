package com.ok4ib.paride.fetcher;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import com.ok4ib.paride.fetcher.exceptions.HttpFetchException;
import com.ok4ib.paride.model.WebSourceUri;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.util.concurrent.atomic.AtomicReference;

class HttpFetcherTest {

	@Test
	void shouldRejectNullHttpClient() {
		assertThrows(NullPointerException.class, () -> new HttpFetcher(null, 1024));
	}

	@Test
	void shouldRejectZeroMaxBodySize() {
		assertThrows(IllegalArgumentException.class,
				() -> new HttpFetcher(java.net.http.HttpClient.newHttpClient(), 0));
	}

	@Test
	void shouldRejectNegativeMaxBodySize() {
		assertThrows(IllegalArgumentException.class,
				() -> new HttpFetcher(java.net.http.HttpClient.newHttpClient(), -1));
	}
	
	@Test
	void shouldSendExpectedHttpRequest() throws IOException {
	    AtomicReference<String> method = new AtomicReference<>();
	    AtomicReference<String> path = new AtomicReference<>();
	    AtomicReference<String> accept = new AtomicReference<>();
	    AtomicReference<String> userAgent = new AtomicReference<>();

	    HttpServer server = HttpServer.create(
	            new InetSocketAddress("127.0.0.1", 0), 0);

	    server.createContext("/feed", exchange -> {
	        method.set(exchange.getRequestMethod());
	        path.set(exchange.getRequestURI().getPath());
	        accept.set(exchange.getRequestHeaders().getFirst("Accept"));
	        userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));

	        exchange.sendResponseHeaders(200, -1);
	        exchange.close();
	    });

	    server.start();

	    try {
	        String address = "http://127.0.0.1:"
	                + server.getAddress().getPort() + "/feed";

	        HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 1024);

	        try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
	            assertEquals(200, attempt.httpReport().statusCode());
	        }

	        assertEquals("GET", method.get());
	        assertEquals("/feed", path.get());
	        assertEquals(
	                "application/rss+xml, application/atom+xml, application/xml, text/xml",
	                accept.get());
	        assertEquals("paride-web-reader/0.1", userAgent.get());

	    } finally {
	        server.stop(0);
	    }
	}
	
	@Test
	void shouldReturnNotFoundResponse() throws IOException {
	    HttpServer server = HttpServer.create(
	            new InetSocketAddress("127.0.0.1", 0), 0);

	    server.createContext("/feed", exchange -> {
	        exchange.sendResponseHeaders(404, -1);
	        exchange.close();
	    });

	    server.start();

	    try {
	        String address = "http://127.0.0.1:"
	                + server.getAddress().getPort() + "/feed";

	        HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 1024);

	        try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
	            assertEquals(404, attempt.httpReport().statusCode());
	        }

	    } finally {
	        server.stop(0);
	    }
	}
	
	@Test
	void shouldReturnServerErrorResponse() throws IOException {
	    HttpServer server = HttpServer.create(
	            new InetSocketAddress("127.0.0.1", 0), 0);

	    server.createContext("/feed", exchange -> {
	        exchange.sendResponseHeaders(500, -1);
	        exchange.close();
	    });

	    server.start();

	    try {
	        String address = "http://127.0.0.1:"
	                + server.getAddress().getPort() + "/feed";

	        HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 1024);

	        try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
	            assertEquals(500, attempt.httpReport().statusCode());
	        }

	    } finally {
	        server.stop(0);
	    }
	}
	
	@Test
	void shouldFollowRedirects() throws IOException {
	    HttpServer server = HttpServer.create(
	            new InetSocketAddress("127.0.0.1", 0), 0);

	    server.createContext("/feed", exchange -> {
	        exchange.getResponseHeaders().set("Location", "/redirected");
	        exchange.sendResponseHeaders(302, -1);
	        exchange.close();
	    });

	    server.createContext("/redirected", exchange -> {
	        exchange.sendResponseHeaders(200, -1);
	        exchange.close();
	    });

	    server.start();

	    try {
	        String address = "http://127.0.0.1:"
	                + server.getAddress().getPort() + "/feed";

	        HttpFetcher fetcher = new HttpFetcher();

	        try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
	            assertEquals(200, attempt.httpReport().statusCode());
	            assertEquals(
	                    "/redirected",
	                    attempt.httpReport().finalUri().value().getPath()
	            );
	        }

	    } finally {
	        server.stop(0);
	    }
	}
	
	@Test
	void shouldRejectResponseBodyExceedingMaxSize() throws IOException {
	    HttpServer server = HttpServer.create(
	            new InetSocketAddress("127.0.0.1", 0), 0);

	    byte[] body = "This response exceeds the limit".getBytes();

	    server.createContext("/feed", exchange -> {
	        exchange.sendResponseHeaders(200, body.length);
	        exchange.getResponseBody().write(body);
	        exchange.close();
	    });

	    server.start();

	    try {
	        String address = "http://127.0.0.1:"
	                + server.getAddress().getPort() + "/feed";

	        HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 10);

	        try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
	            assertThrows(
	                    IOException.class,
	                    () -> attempt.bodyInputStream().readAllBytes()
	            );
	        }

	    } finally {
	        server.stop(0);
	    }
	}
	
	@Test
	void shouldAcceptResponseBodyWithinMaxSize() throws IOException {
	    HttpServer server = HttpServer.create(
	            new InetSocketAddress("127.0.0.1", 0), 0);

	    byte[] body = "Hello Paride".getBytes();

	    server.createContext("/feed", exchange -> {
	        exchange.sendResponseHeaders(200, body.length);
	        exchange.getResponseBody().write(body);
	        exchange.close();
	    });

	    server.start();

	    try {
	        String address = "http://127.0.0.1:"
	                + server.getAddress().getPort() + "/feed";

	        HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), body.length);

	        try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
	            assertArrayEquals(
	                    body,
	                    attempt.bodyInputStream().readAllBytes()
	            );
	        }

	    } finally {
	        server.stop(0);
	    }
	}
	
	@Test
	void shouldRestoreInterruptStatusWhenRequestIsInterrupted() {
	    HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 1024);

	    Thread.currentThread().interrupt();

	    try {
	        HttpFetchException exception = assertThrows(
	                HttpFetchException.class,
	                () -> fetcher.fetch(
	                        WebSourceUri.parse("http://127.0.0.1:8080/feed"))
	        );

	        assertInstanceOf(InterruptedException.class, exception.getCause());
	        assertTrue(Thread.currentThread().isInterrupted());

	    } finally {
	        Thread.interrupted();
	    }
	}
}