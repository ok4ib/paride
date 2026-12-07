package com.ok4ib.paride.fetcher; 
 
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.UnknownHostException; 
import java.net.http.HttpClient; 
import java.net.http.HttpConnectTimeoutException; 
import java.net.http.HttpRequest; 
import java.net.http.HttpResponse; 
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import javax.net.ssl.SSLException;

import com.ok4ib.paride.fetcher.exceptions.HostResolutionException;
import com.ok4ib.paride.fetcher.exceptions.HttpFetchException;
import com.ok4ib.paride.fetcher.exceptions.HttpTransportException;
import com.ok4ib.paride.io.SizeLimitedInputStream;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.http.HttpAttempt;
import com.ok4ib.paride.model.http.HttpReport;
import com.ok4ib.paride.util.ThrowableUtils;

 
public class HttpFetcher { 
 
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10); 
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5); 
    private static final long DEFAULT_MAX_BODY_SIZE_BYTES = 5 * 1024 * 1024;
 
    private static final String ACCEPT_HEADER = "application/rss+xml, application/atom+xml, application/xml, text/xml"; 
    private static final String USER_AGENT = "paride-web-reader/0.1"; 
 
    private final HttpClient client; 
    private final long maxBodySizeBytes;
 
	public HttpFetcher() {
		this(HttpClient.newBuilder()
				.connectTimeout(CONNECT_TIMEOUT)
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build(), DEFAULT_MAX_BODY_SIZE_BYTES);
	}
 
    public HttpFetcher(HttpClient client, long maxBodySizeBytes) { 
        this.client = Objects.requireNonNull(client, "client must not be null"); 
        if (maxBodySizeBytes <= 0) {
            throw new IllegalArgumentException("maxBodySizeBytes must be positive");
        }
        this.maxBodySizeBytes = maxBodySizeBytes;
    } 
 
    public HttpAttempt fetch(WebSourceUri uri) throws HttpFetchException{ 
        Objects.requireNonNull(uri, "uri must not be null"); 
        HttpRequest request = buildRequest(uri);
        
        Instant startTime = Instant.now();
        HttpResponse<InputStream> response = executeRequest(request);
        Duration elapsed = Duration.between(startTime, Instant.now());

        return buildAttempt(uri, response, elapsed);
    }
    
    private HttpRequest buildRequest(WebSourceUri uri) {
        return HttpRequest.newBuilder()
                .uri(uri.value())
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .header("Accept", ACCEPT_HEADER)
                .header("User-Agent", USER_AGENT)
                .build();
    }
    
    private HttpAttempt buildAttempt(WebSourceUri requestedUri, HttpResponse<InputStream> response, Duration elapsed) {
        // Lo stream viene protetto dal limite di dimensione
        InputStream limitedStream = new SizeLimitedInputStream(response.body(), maxBodySizeBytes);

        // Si compila il report passando direttamente la Duration
        HttpReport report = new HttpReport(
                requestedUri,
                response.statusCode(),
                WebSourceUri.parse(response.uri().toString()),
                response.headers(),
                elapsed
        );

        return new HttpAttempt(report, limitedStream);
    }
    
	/**
	 * Executes the HTTP request and normalizes interruptions and argument errors
	 * into {@link HttpFetchException}.
	 *
	 * <p>
	 * Restores the interrupt status on the current thread when
	 * {@link InterruptedException} occurs and delegates {@link IOException} mapping
	 * to {@link #toTransportException(IOException)} while preserving the original
	 * cause chain.
	 * </p>
	 *
	 * @param request the HTTP request to send
	 * @return the HTTP response with a body stream
	 * @throws HttpFetchException if execution is interrupted, invalid, or fails at
	 *                            the transport level
	 */
	private HttpResponse<InputStream> executeRequest(HttpRequest request) throws HttpFetchException {
		try {
			return client.send(request, HttpResponse.BodyHandlers.ofInputStream());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new HttpFetchException("The request operation was interrupted", e);
		} catch (UnresolvedAddressException e) {
			throw new HostResolutionException("Unable to resolve the server hostname", e);
		} catch (IllegalArgumentException e) {
			throw new HttpFetchException("The given request was not properly built", e);
		} catch (IOException e) {
			throw toTransportException(e);
		}
	}

	/**
	 * Maps transport-level {@link IOException}s from {@link HttpClient} into domain
	 * transport exceptions.
	 *
	 * <p>
	 * Hostname resolution failures under NIO-backed {@link HttpClient} often
	 * surface as a {@link ConnectException} wrapping an
	 * {@link UnresolvedAddressException} (sometimes deeper in the cause chain)
	 * rather than a direct {@link UnknownHostException}; see OpenJDK issues such as
	 * {@code JDK-8345105} and {@code JDK-8257702}. Both are normalized to
	 * {@link HostResolutionException} before the generic {@link ConnectException}
	 * check.
	 * </p>
	 *
	 * @param e the transport {@link IOException} thrown during request execution
	 * @return a corresponding {@link HttpTransportException} with {@code e}
	 *         preserved as cause
	 */
    private HttpTransportException toTransportException(IOException e) {
        if (e instanceof HttpConnectTimeoutException) {
            return new HttpTransportException("HTTP connection timed out", e);
        }
        if (e instanceof HttpTimeoutException) {
            return new HttpTransportException("HTTP request timed out", e);
        }
        if (ThrowableUtils.hasCause(e, UnknownHostException.class) || ThrowableUtils.hasCause(e, UnresolvedAddressException.class)) {
            return new HostResolutionException("Unable to resolve the server hostname", e);
        }
        if (e instanceof ConnectException) {
            return new HttpTransportException("Unable to connect to the HTTP server", e);
        }
        if (e instanceof SSLException) {
            return new HttpTransportException("TLS communication failed", e);
        }
        return new HttpTransportException("Error sending to or receiving from the HTTP server", e);
    }
   
}