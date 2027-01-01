package io.orderkit.otp;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

public class XmlRpcOtpSenderTest {

	private static final String SUCCESS_RESPONSE = "<?xml version=\"1.0\"?>"
			+ "<methodResponse><params><param><value><string>OK</string></value></param></params></methodResponse>";
	private static final String FAULT_RESPONSE = "<?xml version=\"1.0\"?>"
			+ "<methodResponse><fault><value><struct>"
			+ "<member><name>faultCode</name><value><int>1</int></value></member>"
			+ "<member><name>faultString</name><value><string>denied</string></value></member>"
			+ "</struct></value></fault></methodResponse>";

	private HttpServer server;
	private volatile int responseStatus;
	private volatile String responseBody;
	private volatile String capturedBody;

	@Before
	public void setUp() throws Exception {
		responseStatus = 200;
		responseBody = SUCCESS_RESPONSE;
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/rpc", new HttpHandler() {
			@Override
			public void handle(HttpExchange exchange) throws IOException {
				capturedBody = read(exchange.getRequestBody());
				byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().set("Content-Type", "text/xml; charset=UTF-8");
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
	public void sendsXmlRpcRequestWithCredentialsAndMessage() {
		XmlRpcOtpSender sender = new XmlRpcOtpSender(endpoint(), "sms.send", "api-id", "api-key", "SENDER");

		sender.send("01012345678", "signup", "654321");

		assertTrue(capturedBody.contains("<methodName>sms.send</methodName>"));
		assertTrue(capturedBody.contains("api-id"));
		assertTrue(capturedBody.contains("api-key"));
		assertTrue(capturedBody.contains("SENDER"));
		assertTrue(capturedBody.contains("01012345678"));
		assertTrue(capturedBody.contains("[OrderKit] 인증번호 [654321]"));
	}

	@Test(expected = OtpDeliveryException.class)
	public void wrapsFaultAsDeliveryException() {
		responseBody = FAULT_RESPONSE;
		XmlRpcOtpSender sender = new XmlRpcOtpSender(endpoint(), "sms.send", "api-id", "api-key", "SENDER");
		sender.send("01012345678", "signup", "654321");
	}

	private String endpoint() {
		return "http://127.0.0.1:" + server.getAddress().getPort() + "/rpc";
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
