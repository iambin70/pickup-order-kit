package io.orderkit.idempotency;

public final class IdempotencyRecord {

	private final String key;
	private final String fingerprint;
	private final IdempotencyStatus status;
	private final int responseStatus;
	private final String responseContentType;
	private final String responseBody;
	private final long createdAtMillis;
	private final long completedAtMillis;
	private final long expiresAtMillis;

	public IdempotencyRecord(String key, String fingerprint, IdempotencyStatus status,
			int responseStatus, String responseContentType, String responseBody,
			long createdAtMillis, long completedAtMillis, long expiresAtMillis) {
		this.key = key;
		this.fingerprint = fingerprint;
		this.status = status;
		this.responseStatus = responseStatus;
		this.responseContentType = responseContentType;
		this.responseBody = responseBody;
		this.createdAtMillis = createdAtMillis;
		this.completedAtMillis = completedAtMillis;
		this.expiresAtMillis = expiresAtMillis;
	}

	public String getKey() {
		return key;
	}

	public String getFingerprint() {
		return fingerprint;
	}

	public IdempotencyStatus getStatus() {
		return status;
	}

	public int getResponseStatus() {
		return responseStatus;
	}

	public String getResponseContentType() {
		return responseContentType;
	}

	public String getResponseBody() {
		return responseBody;
	}

	public long getCreatedAtMillis() {
		return createdAtMillis;
	}

	public long getCompletedAtMillis() {
		return completedAtMillis;
	}

	public long getExpiresAtMillis() {
		return expiresAtMillis;
	}
}
