package io.orderkit.notification;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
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

public class LegacyGcmPushSenderTest {

	private HttpServer server;
	private volatile int responseStatus;
	private volatile String responseBody;
	private volatile String capturedAuthorization;
	private volatile String capturedBody;

	@Before
	public void setUp() throws Exception {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/send", new HttpHandler() {
			@Override
			public void handle(HttpExchange exchange) throws IOException {
				capturedAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
				capturedBody = read(exchange.getRequestBody());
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
	public void sendsLegacyGcmFormatAndParsesSuccess() {
		responseStatus = 200;
		responseBody = "{\"success\":1,\"failure\":0,\"results\":[{\"message_id\":\"m-1\"}]}";
		PushMessage message = new PushMessage("device-token", "픽업 알림", "주문이 준비되었습니다",
				Collections.singletonMap("orderId", "7"));

		PushResult result = sender().send(message);

		assertTrue(result.isSuccess());
		assertEquals("m-1", result.getMessageId());
		assertEquals("key=server-key", capturedAuthorization);
		assertTrue(capturedBody.contains("\"registration_ids\":[\"device-token\"]"));
		assertTrue(capturedBody.contains("\"title\":\"픽업 알림\""));
		assertTrue(capturedBody.contains("\"orderId\":\"7\""));
	}

	@Test
	public void mapsTransientGcmErrorAsRetryable() {
		responseStatus = 200;
		responseBody = "{\"success\":0,\"failure\":1,\"results\":[{\"error\":\"Unavailable\"}]}";

		PushResult result = sender().send(message());

		assertFalse(result.isSuccess());
		assertEquals("Unavailable", result.getErrorCode());
		assertTrue(result.isRetryable());
	}

	@Test
	public void mapsHttpErrors() {
		responseStatus = 503;
		responseBody = "overloaded";

		PushResult serverError = sender().send(message());
		assertFalse(serverError.isSuccess());
		assertEquals("HTTP_503", serverError.getErrorCode());
		assertTrue(serverError.isRetryable());

		responseStatus = 400;
		responseBody = "bad request";
		PushResult clientError = sender().send(message());
		assertFalse(clientError.isSuccess());
		assertEquals("HTTP_400", clientError.getErrorCode());
		assertFalse(clientError.isRetryable());
	}

	private LegacyGcmPushSender sender() {
		return new LegacyGcmPushSender(new UrlConnectionHttpTransport(), endpoint(), "server-key");
	}

	private String endpoint() {
		return "http://127.0.0.1:" + server.getAddress().getPort() + "/send";
	}

	private static PushMessage message() {
		return new PushMessage("device-token", "t", "b", null);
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
