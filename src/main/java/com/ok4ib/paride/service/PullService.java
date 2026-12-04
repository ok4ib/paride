package com.ok4ib.paride.service;

import java.io.IOException;
import java.time.Instant;
import java.util.Objects;

import com.ok4ib.paride.fetcher.HttpFetcher;
import com.ok4ib.paride.fetcher.exceptions.HttpFetchException;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.http.HttpAttempt;
import com.ok4ib.paride.model.parsing.ParsingAttempt;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.parser.XmlSourceParser;
import com.ok4ib.paride.parser.exceptions.WebSourceSizeExceededException;
import com.ok4ib.paride.parser.exceptions.XmlSourceParsingException;
import com.ok4ib.paride.service.exception.PullException;

public class PullService {

    private final HttpFetcher httpFetcher;
    private final XmlSourceParser parser;

    public PullService(HttpFetcher httpFetcher, XmlSourceParser parser) {
        this.httpFetcher = Objects.requireNonNull(httpFetcher, "httpFetcher must not be null");
        this.parser = Objects.requireNonNull(parser, "parser must not be null");
    }

    public PullAttempt pullSource(SavedSubscription subscription) {
    	return pullSource(subscription.sourceUri());
    }
    public PullAttempt pullSource(WebSourceUri uri) {
        Objects.requireNonNull(uri, "uri must not be null");

        // 1. Esegue il fetch di rete
        HttpAttempt httpAttempt;
		try {
			httpAttempt = httpFetcher.fetch(uri);
		} catch (HttpFetchException e) {
		    String detail = (e.getMessage() != null && !e.getMessage().isBlank())
		            ? ": " + e.getMessage()
		            : "";
		    throw new PullException("Failed to fetch feed for uri: " + uri + detail, e);
		}

        ParsingAttempt parsingAttempt;
        try (httpAttempt) {
            parsingAttempt = parser.parse(httpAttempt.bodyInputStream());
            
        } catch (WebSourceSizeExceededException e) {
            throw new PullException("Feed size exceeded the maximum allowed limit for URI: " + uri, e);
            
        } catch (XmlSourceParsingException e) {
            throw new PullException("Failed to parse XML feed structure for URI: " + uri, e);
            
        } catch (IOException e) {
            throw new PullException("I/O error while reading feed stream body for URI: " + uri, e);
            
        } catch (Exception e) {
            throw new PullException("Unexpected error during feed parsing for URI: " + uri, e);
        }

        Instant fetchedAt = Instant.now();

        return new PullAttempt(
            httpAttempt.httpReport(),
            parsingAttempt,
            fetchedAt
        );
    }
    
}