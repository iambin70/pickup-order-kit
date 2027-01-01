package io.orderkit.notification;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

public class UrlConnectionHttpTransportTest {

	private HttpServer server;
	private volatile String method;
	private volatile String receivedHeader;
	private volatile String receivedBody;
	private volatile int responseStatus;
	private volatile String responseBody;

	@Before
	public void setUp() throws Exception {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/echo", new HttpHandler() {
			@Override
			public void handle(HttpExchange exchange) throws IOException {
				method = exchange.getRequestMethod();
				receivedHeader = exchange.getRequestHeaders().getFirst("X-Test");
				receivedBody = read(exchange.getRequestBody());
				byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(responseStatus, bytes.length);
				OutputStream out = exchange.getResponseBody();
				try {
					out.write(bytes);
				} finally {
					out.close();
				}
			}
		});
		server.start();
	}

	@After
	public void tearDown() {
		server.stop(0);
	}

	@Test
	public void postsHeadersAndBodyAndReadsResponse() throws Exception {
		responseStatus = 200;
		responseBody = "ok-response";
		UrlConnectionHttpTransport transport = new UrlConnectionHttpTransport();

		HttpResponse response = transport.post(url(), Collections.singletonMap("X-Test", "v1"), "{\"a\":한글}");

		assertEquals(200, response.getStatusCode());
		assertEquals("ok-response", response.getBody());
		assertEquals("POST", method);
		assertEquals("v1", receivedHeader);
		assertEquals("{\"a\":한글}", receivedBody);
	}

	@Test
	public void returnsErrorBodyForErrorStatus() throws Exception {
		responseStatus = 500;
		responseBody = "server error";

		HttpResponse response = new UrlConnectionHttpTransport().post(url(), null, "body");

		assertEquals(500, response.getStatusCode());
		assertTrue(response.getBody().contains("server error"));
	}

	private String url() {
		return "http://127.0.0.1:" + server.getAddress().getPort() + "/echo";
	}

	private static String read(InputStream input) throws IOException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		byte[] buffer = new byte[512];
		int read;
		while ((read = input.read(buffer)) >= 0) {
			output.write(buffer, 0, read);
		}
		input.close();
		return new String(output.toByteArray(), StandardCharsets.UTF_8);
	}
}
