package com.ok4ib.paride.webui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;

import org.junit.jupiter.api.Test;

public class LocalHttpServerTest {
	
	@Test
    void shouldStartOnAvailablePort() throws IOException {
        try (LocalHttpServer server = new LocalHttpServer(
                InetAddress.getLoopbackAddress(), 0)) {

            server.start();

            assertTrue(server.getPort() > 0);
        }
    }
	
	@Test
    void shouldBindToSpecifiedAddress() throws IOException {
        InetAddress address = InetAddress.getLoopbackAddress();

        try (LocalHttpServer server = new LocalHttpServer(address, 0)) {
            server.start();

            assertEquals(
                address,
                server.getBoundAddress()
            );
        }
    }
}
