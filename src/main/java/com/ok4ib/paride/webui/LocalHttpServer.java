package com.ok4ib.paride.webui;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;

public final class LocalHttpServer {

    private final HttpServer server;

    public LocalHttpServer(int port) throws IOException {
        // Avvia il server sulla porta richiesta (es. 0 per una porta libera casuale)
        this.server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);

        // Shutdown hook pulito
        Runtime.getRuntime().addShutdownHook(
            new Thread(() -> {
                System.out.println("Arresto del server HTTP...");
                this.server.stop(0);
            })
        );
    }

    public void registerContext(String path, HttpHandler handler) {
        server.createContext(path, handler);
    }

    public void start() {
        server.start();
    }

    public int getPort() {
        return server.getAddress().getPort();
    }
}