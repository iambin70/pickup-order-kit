package io.orderkit.notification;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PushMessage {

	private final String token;
	private final String title;
	private final String body;
	private final Map<String, String> data;

	public PushMessage(String token, String title, String body, Map<String, String> data) {
		if (token == null || token.trim().length() == 0) {
			throw new IllegalArgumentException("token must not be empty");
		}
		if (title == null || body == null) {
			throw new IllegalArgumentException("title and body must not be null");
		}
		this.token = token.trim();
		this.title = title;
		this.body = body;
		Map<String, String> copy = new LinkedHashMap<String, String>();
		if (data != null) {
			for (Map.Entry<String, String> entry : data.entrySet()) {
				if (entry.getKey() != null && entry.getValue() != null) {
					copy.put(entry.getKey(), entry.getValue());
				}
			}
		}
		this.data = Collections.unmodifiableMap(copy);
	}

	public String getToken() {
		return token;
	}

	public String getTitle() {
		return title;
	}

	public String getBody() {
		return body;
	}

	public Map<String, String> getData() {
		return data;
	}
}
