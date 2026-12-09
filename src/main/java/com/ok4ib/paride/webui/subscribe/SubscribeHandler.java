
package com.ok4ib.paride.webui.subscribe;

import java.io.IOException;
import java.util.Locale;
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
import com.ok4ib.paride.webui.BaseHandler;
import com.ok4ib.paride.webui.LocaleResolver;
import com.ok4ib.paride.webui.cache.LocalizedPageCache;
import com.sun.net.httpserver.HttpExchange;

public class SubscribeHandler extends BaseHandler {

    private record HandlerResponse(
            int statusCode,
            String html,
            String redirectLocation
    ) {}

    private static final String SUBSCRIBE_PAGE = "subscribe.html";

    private final SubscriptionService subscriptionService;
    private final LocaleResolver localeResolver;

    public SubscribeHandler(
            SubscriptionService subscriptionService,
            LocaleResolver localeResolver
    ) {
        this.subscriptionService = Objects.requireNonNull(
                subscriptionService,
                "subscriptionService cannot be null"
        );
        this.localeResolver = Objects.requireNonNull(
                localeResolver,
                "localeResolver cannot be null"
        );
    }

    @Override
    public void handle(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();

        if (!"GET".equalsIgnoreCase(method) && !"POST".equalsIgnoreCase(method)) {
            exchange.getResponseHeaders().set("Allow", "GET, POST");
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }

        String acceptLanguage = exchange.getRequestHeaders().getFirst("Accept-Language");
        Locale locale = localeResolver.resolve(acceptLanguage);

        String template = LocalizedPageCache.getPage(SUBSCRIBE_PAGE, locale);
        SubscribeTemplateRenderer renderer = new SubscribeTemplateRenderer(template, locale);

        HandlerResponse response;

        if ("GET".equalsIgnoreCase(method)) {
            response = new HandlerResponse(
                    200,
                    renderer.renderInitial(),
                    null
            );
        } else {
            response = handlePost(exchange, renderer);
        }

        if (response.redirectLocation() != null) {
            sendRedirect(exchange, response.redirectLocation());
        } else {
            sendHtml(exchange, response.statusCode(), response.html());
        }
    }

    private HandlerResponse handlePost(
            HttpExchange exchange,
            SubscribeTemplateRenderer renderer
    ) throws IOException {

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
                SubscriptionOptions invalidWebsiteOptions =
                        new SubscriptionOptions(name, null);

                return new HandlerResponse(
                        400,
                        renderForm(
                                renderer,
                                invalidWebsiteOptions,
                                rawUri,
                                null,
                                "L'URL del sito web non è valido."
                        ),
                        null
                );
            }
        }

        SubscriptionOptions options = new SubscriptionOptions(name, parsedWebsite);

        if (rawUri.isBlank()) {
            return new HandlerResponse(
                    400,
                    renderForm(
                            renderer,
                            options,
                            rawUri,
                            null,
                            "Inserisci un URI valido per il feed."
                    ),
                    null
            );
        }

        WebSourceUri parsedUri;

        try {
            parsedUri = WebSourceUri.parse(rawUri.trim());
        } catch (IllegalArgumentException e) {
            return new HandlerResponse(
                    400,
                    renderForm(
                            renderer,
                            options,
                            rawUri,
                            null,
                            "L'URI inserito non è valido."
                    ),
                    null
            );
        }

        if ("confirm".equals(action) && !token.isBlank()) {
            return handleConfirm(renderer, token, parsedUri, options);
        }

        return handlePreview(renderer, parsedUri, options);
    }

    private HandlerResponse handleConfirm(
            SubscribeTemplateRenderer renderer,
            String token,
            WebSourceUri parsedUri,
            SubscriptionOptions options
    ) {
        try {
            Optional<PullAttempt> confirmed =
                    subscriptionService.confirmSubscription(token, options);

            if (confirmed.isPresent()) {
                return new HandlerResponse(
                        303,
                        null,
                        "/subscriptions"
                );
            }

            return new HandlerResponse(
                    400,
                    renderForm(
                            renderer,
                            options,
                            parsedUri.toString(),
                            null,
                            "Anteprima scaduta, già usata o URI modificato: esegui una nuova analisi."
                    ),
                    null
            );

        } catch (PersistenceException e) {
            return new HandlerResponse(
                    500,
                    renderForm(
                            renderer,
                            options,
                            parsedUri.toString(),
                            null,
                            "Errore durante il salvataggio dell'iscrizione. Riprova."
                    ),
                    null
            );
        }
    }

    private HandlerResponse handlePreview(
            SubscribeTemplateRenderer renderer,
            WebSourceUri parsedUri,
            SubscriptionOptions options
    ) {
        try {
            ValidationPreview preview =
                    subscriptionService.previewSubscription(parsedUri, options);

            return new HandlerResponse(
                    200,
                    renderForm(
                            renderer,
                            options,
                            parsedUri.toString(),
                            preview,
                            null
                    ),
                    null
            );

        } catch (RuntimeException e) {
            String errorMessage =
                    ThrowableUtils.hasCause(e, HostResolutionException.class)
                            ? "Impossibile risolvere l'host: verifica l'URL, la connessione o il DNS."
                            : "Impossibile analizzare la sorgente: " + e.getMessage();

            return new HandlerResponse(
                    400,
                    renderForm(
                            renderer,
                            options,
                            parsedUri.toString(),
                            null,
                            errorMessage
                    ),
                    null
            );
        }
    }

    private String renderForm(
            SubscribeTemplateRenderer renderer,
            SubscriptionOptions options,
            String uri,
            ValidationPreview preview,
            String errorMessage
    ) {
        SubscriptionOptions effectiveOptions =
                SubscriptionOptions.emptyIfNull(options);

        String name = effectiveOptions.customTitle();

        String website = effectiveOptions.customWebsite() != null
                ? effectiveOptions.customWebsite().toString()
                : null;

        if (errorMessage != null && !errorMessage.isBlank()) {
            return renderer.renderError(name, website, uri, errorMessage);
        }

        if (preview != null) {
            return renderer.renderPreview(name, website, uri, preview);
        }

        return renderer.renderInitial();
    }
}
