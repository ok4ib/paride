package com.ok4ib.paride.webui.subscriptions;

import java.util.Locale;
import java.util.Objects;

import com.sun.net.httpserver.HttpExchange;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.webui.BaseHandler;
import com.ok4ib.paride.webui.LocaleResolver;

public final class SubscriptionsHandler extends BaseHandler {

  private final SubscriptionService subscriptionService;
  private final LocaleResolver localeResolver;
  private final SubscriptionsRenderer subscriptionsRenderer;

  public SubscriptionsHandler(
      SubscriptionService subscriptionService,
      LocaleResolver localeResolver,
      SubscriptionsRenderer subscriptionsRenderer) {
    this.subscriptionService = Objects.requireNonNull(subscriptionService);
    this.localeResolver = Objects.requireNonNull(localeResolver);
    this.subscriptionsRenderer = Objects.requireNonNull(subscriptionsRenderer);
  }

  @Override
  public void handle(HttpExchange exchange) throws Exception {

    if (!isMethodAllowed(exchange, "GET")) {
      return;
    }

    Locale locale = resolveLocale(exchange, localeResolver);

    String html = subscriptionsRenderer.render(subscriptionService.getAllSubscriptions(), locale);

    sendHtml(exchange, 200, html);
  }
}
