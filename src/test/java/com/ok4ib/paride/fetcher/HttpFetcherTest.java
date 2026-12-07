package com.ok4ib.paride.fetcher;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import com.ok4ib.paride.fetcher.exceptions.HostResolutionException;
import com.ok4ib.paride.fetcher.exceptions.HttpFetchException;
import com.ok4ib.paride.fetcher.exceptions.HttpTransportException;
import com.ok4ib.paride.model.WebSourceUri;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.Authenticator;
import java.net.ConnectException;
import java.net.CookieHandler;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.PushPromiseHandler;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;

class HttpFetcherTest {

	/**
	 * Test double for simulating exceptions thrown by {@link HttpClient#send}.
	 *
	 * <p>
	 * Supports {@link IOException}, {@link InterruptedException}, and
	 * {@link RuntimeException}.
	 * </p>
	 */
	private static class FailingHttpClient extends HttpClient {
		private final Exception exception;

		FailingHttpClient(Exception exception) {
			this.exception = exception;
		}

		@Override
		public Optional<CookieHandler> cookieHandler() {
			return Optional.empty();
		}

		@Override
		public Optional<Duration> connectTimeout() {
			return Optional.empty();
		}

		@Override
		public Redirect followRedirects() {
			return Redirect.NEVER;
		}

		@Override
		public Optional<ProxySelector> proxy() {
			return Optional.empty();
		}

		@Override
		public SSLContext sslContext() {
			try {
				return SSLContext.getDefault();
			} catch (NoSuchAlgorithmException e) {
				throw new IllegalStateException(e);
			}
		}

		@Override
		public SSLParameters sslParameters() {
			return new SSLParameters();
		}

		@Override
		public Optional<Authenticator> authenticator() {
			return Optional.empty();
		}

		@Override
		public Version version() {
			return Version.HTTP_1_1;
		}

		@Override
		public Optional<Executor> executor() {
			return Optional.empty();
		}

		@Override
		public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler)
				throws IOException, InterruptedException {

			if (exception instanceof IOException e) {
				throw e;
			}

			if (exception instanceof InterruptedException e) {
				throw e;
			}

			if (exception instanceof RuntimeException e) {
				throw e;
			}

			throw new IllegalStateException("Unsupported exception type", exception);
		}

		@Override
		public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
				BodyHandler<T> responseBodyHandler) {
			throw new UnsupportedOperationException();
		}

		@Override
		public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, BodyHandler<T> responseBodyHandler,
				PushPromiseHandler<T> pushPromiseHandler) {
			throw new UnsupportedOperationException();
		}

	}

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

		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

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
			String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/feed";

			HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 1024);

			try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
				assertEquals(200, attempt.httpReport().statusCode());
			}

			assertEquals("GET", method.get());
			assertEquals("/feed", path.get());
			assertEquals("application/rss+xml, application/atom+xml, application/xml, text/xml", accept.get());
			assertEquals("paride-web-reader/0.1", userAgent.get());

		} finally {
			server.stop(0);
		}
	}

	@Test
	void shouldReturnNotFoundResponse() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

		server.createContext("/feed", exchange -> {
			exchange.sendResponseHeaders(404, -1);
			exchange.close();
		});

		server.start();

		try {
			String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/feed";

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
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

		server.createContext("/feed", exchange -> {
			exchange.sendResponseHeaders(500, -1);
			exchange.close();
		});

		server.start();

		try {
			String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/feed";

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
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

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
			String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/feed";

			HttpFetcher fetcher = new HttpFetcher();

			try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
				assertEquals(200, attempt.httpReport().statusCode());
				assertEquals("/redirected", attempt.httpReport().finalUri().value().getPath());
			}

		} finally {
			server.stop(0);
		}
	}

	@Test
	void shouldRejectResponseBodyExceedingMaxSize() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

		byte[] body = "This response exceeds the limit".getBytes();

		server.createContext("/feed", exchange -> {
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});

		server.start();

		try {
			String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/feed";

			HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), 10);

			try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
				assertThrows(IOException.class, () -> attempt.bodyInputStream().readAllBytes());
			}

		} finally {
			server.stop(0);
		}
	}

	@Test
	void shouldAcceptResponseBodyWithinMaxSize() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

		byte[] body = "Hello Paride".getBytes();

		server.createContext("/feed", exchange -> {
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});

		server.start();

		try {
			String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/feed";

			HttpFetcher fetcher = new HttpFetcher(HttpClient.newHttpClient(), body.length);

			try (var attempt = fetcher.fetch(WebSourceUri.parse(address))) {
				assertArrayEquals(body, attempt.bodyInputStream().readAllBytes());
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
			HttpFetchException exception = assertThrows(HttpFetchException.class,
					() -> fetcher.fetch(WebSourceUri.parse("http://127.0.0.1:8080/feed")));

			assertInstanceOf(InterruptedException.class, exception.getCause());
			assertTrue(Thread.currentThread().isInterrupted());

		} finally {
			Thread.interrupted();
		}
	}

	@Test
	void shouldWrapIllegalArgumentException() {
		IllegalArgumentException cause = new IllegalArgumentException("Invalid request");

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HttpFetchException exception = assertThrows(HttpFetchException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertSame(cause, exception.getCause());
	}

	@Test
	void shouldWrapGenericIOException() {
		IOException cause = new IOException("Simulated I/O failure");

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HttpTransportException exception = assertThrows(HttpTransportException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertSame(cause, exception.getCause());
	}

	@Test
	void shouldWrapConnectionTimeoutException() {
		HttpConnectTimeoutException cause = new HttpConnectTimeoutException("Simulated connection timeout");

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HttpTransportException exception = assertThrows(HttpTransportException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertEquals("HTTP connection timed out", exception.getMessage());
		assertSame(cause, exception.getCause());
	}

	@Test
	void shouldWrapRequestTimeoutException() {
		HttpTimeoutException cause = new HttpTimeoutException("Simulated request timeout");

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HttpTransportException exception = assertThrows(HttpTransportException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertEquals("HTTP request timed out", exception.getMessage());
		assertSame(cause, exception.getCause());
	}

	@Test
	void shouldWrapUnknownHostException() {
		UnknownHostException cause = new UnknownHostException("Simulated unknown host");

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HostResolutionException exception = assertThrows(HostResolutionException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertEquals("Unable to resolve the server hostname", exception.getMessage());
		assertSame(cause, exception.getCause());
	}

	@Test
	void shouldWrapUnknownHostExceptionAsNestedCause() {
		UnknownHostException dnsCause = new UnknownHostException("Simulated unknown host");

		IOException cause = new IOException("Simulated I/O failure", dnsCause);

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HostResolutionException exception = assertThrows(HostResolutionException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertSame(cause, exception.getCause());
	}

	@Test
	void shouldWrapUnresolvedAddressException() {
		UnresolvedAddressException cause = new UnresolvedAddressException();

		HttpClient client = new FailingHttpClient(cause);
		HttpFetcher fetcher = new HttpFetcher(client, 1024);

		HostResolutionException exception = assertThrows(HostResolutionException.class,
				() -> fetcher.fetch(WebSourceUri.parse("http://localhost/feed")));

		assertEquals("Unable to resolve the server hostname", exception.getMessage());
		assertSame(cause, exception.getCause());
	}
	
	@Test
	void shouldWrapUnresolvedAddressExceptionAsNestedCause() {
	    UnresolvedAddressException addressCause =
	            new UnresolvedAddressException();

	    IOException cause =
	            new IOException("Simulated I/O failure", addressCause);

	    HttpClient client = new FailingHttpClient(cause);
	    HttpFetcher fetcher = new HttpFetcher(client, 1024);

	    HostResolutionException exception = assertThrows(
	            HostResolutionException.class,
	            () -> fetcher.fetch(
	                    WebSourceUri.parse("http://localhost/feed"))
	    );

	    assertSame(cause, exception.getCause());
	}
	
	@Test
	void shouldWrapConnectException() {
	    ConnectException cause =
	            new ConnectException("Simulated connection failure");

	    HttpClient client = new FailingHttpClient(cause);
	    HttpFetcher fetcher = new HttpFetcher(client, 1024);

	    HttpTransportException exception = assertThrows(
	            HttpTransportException.class,
	            () -> fetcher.fetch(
	                    WebSourceUri.parse("http://localhost/feed"))
	    );

	    assertEquals(
	            "Unable to connect to the HTTP server",
	            exception.getMessage()
	    );
	    assertSame(cause, exception.getCause());
	}
	
	@Test
	void shouldWrapSSLException() {
	    SSLException cause =
	            new SSLException("Simulated TLS failure");

	    HttpClient client = new FailingHttpClient(cause);
	    HttpFetcher fetcher = new HttpFetcher(client, 1024);

	    HttpTransportException exception = assertThrows(
	            HttpTransportException.class,
	            () -> fetcher.fetch(
	                    WebSourceUri.parse("https://localhost/feed"))
	    );

	    assertEquals("TLS communication failed", exception.getMessage());
	    assertSame(cause, exception.getCause());
	}
}
