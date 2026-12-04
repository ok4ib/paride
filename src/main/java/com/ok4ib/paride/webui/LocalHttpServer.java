package com.ok4ib.paride.webui;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Objects;

public final class LocalHttpServer implements AutoCloseable{

    private final HttpServer server;

    public LocalHttpServer(InetAddress inetAddress, int port) throws IOException {
    	Objects.requireNonNull(inetAddress, "address cannot be null");
        this.server = HttpServer.create(new InetSocketAddress(inetAddress, port), 0);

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
    
    public InetAddress getBoundAddress() {
        return server.getAddress().getAddress();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}