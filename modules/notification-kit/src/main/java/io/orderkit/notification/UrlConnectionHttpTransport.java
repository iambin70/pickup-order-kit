package io.orderkit.notification;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * HttpURLConnection 기반 HTTP POST 전송 구현.
 */
public class UrlConnectionHttpTransport implements HttpTransport {

	private final int connectTimeoutMillis;
	private final int readTimeoutMillis;

	public UrlConnectionHttpTransport() {
		this(3000, 5000);
	}

	public UrlConnectionHttpTransport(int connectTimeoutMillis, int readTimeoutMillis) {
		if (connectTimeoutMillis < 1 || readTimeoutMillis < 1) {
			throw new IllegalArgumentException("timeouts must be positive");
		}
		this.connectTimeoutMillis = connectTimeoutMillis;
		this.readTimeoutMillis = readTimeoutMillis;
	}

	@Override
	public HttpResponse post(String url, Map<String, String> headers, String body) throws IOException {
		HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
		try {
			connection.setRequestMethod("POST");
			connection.setConnectTimeout(connectTimeoutMillis);
			connection.setReadTimeout(readTimeoutMillis);
			connection.setDoOutput(true);
			connection.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
			if (headers != null) {
				for (Map.Entry<String, String> entry : headers.entrySet()) {
					if (entry.getKey() != null && entry.getValue() != null) {
						connection.setRequestProperty(entry.getKey(), entry.getValue());
					}
				}
			}
			byte[] payload = body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8);
			OutputStream output = connection.getOutputStream();
			try {
				output.write(payload);
			} finally {
				output.close();
			}
			int status = connection.getResponseCode();
			InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
			return new HttpResponse(status, readFully(input));
		} finally {
			connection.disconnect();
		}
	}

	private static String readFully(InputStream input) throws IOException {
		if (input == null) {
			return "";
		}
		try {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			byte[] buffer = new byte[1024];
			int read;
			while ((read = input.read(buffer)) >= 0) {
				output.write(buffer, 0, read);
			}
			return new String(output.toByteArray(), StandardCharsets.UTF_8);
		} finally {
			input.close();
		}
	}
}
