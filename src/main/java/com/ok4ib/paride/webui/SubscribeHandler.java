package com.ok4ib.paride.webui;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.fetcher.exceptions.HostResolutionException;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.subscription.SubscriptionOptions;
import com.ok4ib.paride.persistence.PersistenceException;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.service.SubscriptionService.ValidationPreview;
import com.ok4ib.paride.util.ThrowableUtils;
import com.ok4ib.paride.webui.cache.TemplatePageCache;
import com.sun.net.httpserver.HttpExchange;

public class SubscribeHandler extends BaseHandler {

	private static final String SUBSCRIBE_PAGE = "subscribe.html";
	private final SubscriptionService subscriptionService;
	private final SubscribeTemplateRenderer renderer;

	public SubscribeHandler(SubscriptionService subscriptionService) {
		this.subscriptionService = Objects.requireNonNull(subscriptionService, "subscriptionService cannot be null");
		String pageWithTopbar = TemplatePageCache.getPage(SUBSCRIBE_PAGE);
		this.renderer = new SubscribeTemplateRenderer(pageWithTopbar);
	}

	@Override
	public void handle(HttpExchange exchange) throws Exception {
		String method = exchange.getRequestMethod();

		if ("GET".equalsIgnoreCase(method)) {
			sendForm(exchange, 200, null, null, null, null);
		} else if ("POST".equalsIgnoreCase(method)) {
			handlePost(exchange);
		} else {
			exchange.getResponseHeaders().set("Allow", "GET, POST");
			exchange.sendResponseHeaders(405, -1);
			exchange.close();
		}
	}

	private void handlePost(HttpExchange exchange) throws IOException {
		String body = readBodyUtf8(exchange);

		String name = extractFormParamOrEmpty(body, "name");
		String rawWebsite = extractFormParamOrEmpty(body, "website");
		String rawUri = extractFormParamOrEmpty(body, "uri");
		String action = extractFormParamOrEmpty(body, "action");
		String token = extractFormParamOrEmpty(body, "token");

		WebSourceUri parsedWebsite = null;
		if (!rawWebsite.isBlank()) {
			try {
				parsedWebsite = WebSourceUri.parse(rawWebsite.trim());
			} catch (IllegalArgumentException e) {
				SubscriptionOptions invalidWebsiteOptions = new SubscriptionOptions(name, null);
				sendForm(exchange, 400, invalidWebsiteOptions, rawUri, null, "L'URL del sito web non è valido.");
				return;
			}
		}

		SubscriptionOptions options = new SubscriptionOptions(name, parsedWebsite);

		if (rawUri.isBlank()) {
			sendForm(exchange, 400, options, rawUri, null, "Inserisci un URI valido per il feed.");
			return;
		}

		WebSourceUri parsedUri;
		try {
			parsedUri = WebSourceUri.parse(rawUri.trim());
		} catch (IllegalArgumentException e) {
			sendForm(exchange, 400, options, rawUri, null, "L'URI inserito non è valido.");
			return;
		}

		if ("confirm".equals(action) && !token.isBlank()) {
			handleConfirm(exchange, token, parsedUri, options);
		} else {
			handlePreview(exchange, parsedUri, options);
		}
	}

	private void handleConfirm(HttpExchange exchange, String token, WebSourceUri parsedUri, SubscriptionOptions options)
			throws IOException {
		try {
			Optional<PullAttempt> confirmed = subscriptionService.confirmSubscription(token, options);
			if (confirmed.isPresent()) {
				sendRedirect(exchange, "/subscriptions");
				return;
			}
			sendForm(
					exchange,
					400,
					options,
					parsedUri.toString(),
					null,
					"Anteprima scaduta, già usata o URI modificato: esegui una nuova analisi."
			);
		} catch (PersistenceException e) {
			sendForm(
					exchange,
					500,
					options,
					parsedUri.toString(),
					null,
					"Errore durante il salvataggio dell'iscrizione. Riprova."
			);
		}
	}

	private void handlePreview(HttpExchange exchange, WebSourceUri parsedUri, SubscriptionOptions options)
			throws IOException {
		try {
			ValidationPreview preview = subscriptionService.previewSubscription(parsedUri, options);
			sendForm(
					exchange,
					200,
					options,
					parsedUri.toString(),
					preview,
					null
			);
		} catch (RuntimeException e) {
			String errorMessage = (ThrowableUtils.hasCause(e, HostResolutionException.class))
					? "Impossibile risolvere l'host: verifica l'URL, la connessione o il DNS."
					: "Impossibile analizzare la sorgente: " + e.getMessage();

			sendForm(
					exchange,
					400,
					options,
					parsedUri.toString(),
					null,
					errorMessage
			);
		}
	}

	private void sendForm(
			HttpExchange exchange,
			int statusCode,
			SubscriptionOptions options,
			String uri,
			ValidationPreview preview,
			String errorMessage
	) throws IOException {
		SubscriptionOptions effectiveOptions = SubscriptionOptions.emptyIfNull(options);
		String name = effectiveOptions.customTitle();
		String website = effectiveOptions.customWebsite() != null
				? effectiveOptions.customWebsite().toString()
				: null;

		String html;
		if (errorMessage != null && !errorMessage.isBlank()) {
			html = renderer.renderError(name, website, uri, errorMessage);
		} else if (preview != null) {
			html = renderer.renderPreview(name, website, uri, preview);
		} else {
			html = renderer.renderInitial();
		}
		sendHtml(exchange, statusCode, html);
	}
}