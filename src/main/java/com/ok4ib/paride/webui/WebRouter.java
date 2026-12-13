package com.ok4ib.paride.webui;

import com.ok4ib.paride.persistence.PersistenceException;
import com.ok4ib.paride.service.EntriesService;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.webui.home.HomeHandler;
import com.ok4ib.paride.webui.home.HomeRenderer;
import com.ok4ib.paride.webui.subscribe.SubscribeHandler;
import com.ok4ib.paride.webui.subscriptions.SubscriptionsHandler;
import com.ok4ib.paride.webui.subscriptions.SubscriptionsRenderer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class WebRouter {

  private static final Logger logger = Logger.getLogger(WebRouter.class.getName());

  private final LocalHttpServer server;
  private final SubscriptionService subscriptionService;
  private final EntriesService entriesService;
  private final LocaleResolver localeResolver;

  public WebRouter(
      LocalHttpServer server,
      SubscriptionService subscriptionService,
      EntriesService entriesService,
      LocaleResolver localeResolver) {
    this.server = Objects.requireNonNull(server, "server cannot be null");
    this.subscriptionService =
        Objects.requireNonNull(subscriptionService, "subscriptionService cannot be null");
    this.entriesService = Objects.requireNonNull(entriesService, "entriesService cannot be null");
    this.localeResolver = Objects.requireNonNull(localeResolver, "localeResolver cannot be null");
    registerRoutes();
  }

  private void registerRoutes() {
    register(
        "/",
        new HomeHandler(entriesService, subscriptionService, localeResolver, new HomeRenderer()));
    register("/css/base.css", new StaticFileHandler("/css/base.css", "text/css; charset=UTF-8"));
    register(
        "/css/reader.css", new StaticFileHandler("/css/reader.css", "text/css; charset=UTF-8"));
    register(
        "/css/subscriptions.css",
        new StaticFileHandler("/css/subscriptions.css", "text/css; charset=UTF-8"));
    register(
        "/css/subscribe.css",
        new StaticFileHandler("/css/subscribe.css", "text/css; charset=UTF-8"));
    register(
        "/subscriptions",
        new SubscriptionsHandler(subscriptionService, localeResolver, new SubscriptionsRenderer()));
    register("/subscribe", new SubscribeHandler(subscriptionService, localeResolver));
  }

  private void register(String path, SafeHttpHandler handler) {
    server.registerContext(path, wrap(handler));
  }

  private HttpHandler wrap(SafeHttpHandler handler) {
    return exchange -> {
      try {
        handler.handle(exchange);
      } catch (PersistenceException e) {
        logger.log(Level.SEVERE, "Database persistence error on " + exchange.getRequestURI(), e);
        sendError(exchange, 500, "Errore interno del server durante l'accesso ai dati.");
      } catch (IllegalArgumentException e) {
        logger.log(Level.WARNING, "Invalid request argument on " + exchange.getRequestURI(), e);
        sendError(exchange, 400, "Richiesta non valida.");
      } catch (Exception e) {
        logger.log(Level.SEVERE, "Unexpected error while handling " + exchange.getRequestURI(), e);
        sendError(exchange, 500, "Errore imprevisto del server.");
      } finally {
        exchange.close();
      }
    };
  }

  private void sendError(HttpExchange exchange, int statusCode, String message) {
    try {
      byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
      exchange.sendResponseHeaders(statusCode, bytes.length);
      try (OutputStream os = exchange.getResponseBody()) {
        os.write(bytes);
      }
    } catch (IOException ioe) {
      logger.log(Level.WARNING, "Failed to send HTTP error response (" + statusCode + ")", ioe);
    }
  }
}
