package com.ok4ib.paride.fetcher;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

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
}