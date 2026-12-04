package com.ok4ib.paride.webui;
import com.sun.net.httpserver.HttpExchange;

@FunctionalInterface
public interface SafeHttpHandler {
    void handle(HttpExchange exchange) throws Exception;
}