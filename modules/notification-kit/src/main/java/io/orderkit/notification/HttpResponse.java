package io.orderkit.notification;

public final class HttpResponse {

	private final int statusCode;
	private final String body;

	public HttpResponse(int statusCode, String body) {
		this.statusCode = statusCode;
		this.body = body == null ? "" : body;
	}

	public int getStatusCode() {
		return statusCode;
	}

	public String getBody() {
		return body;
	}
}
