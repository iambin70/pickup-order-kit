package io.orderkit.notification;

public final class PushResult {

	private final boolean success;
	private final String messageId;
	private final String errorCode;
	private final String errorMessage;
	private final boolean retryable;

	private PushResult(boolean success, String messageId, String errorCode, String errorMessage, boolean retryable) {
		this.success = success;
		this.messageId = messageId;
		this.errorCode = errorCode;
		this.errorMessage = errorMessage;
		this.retryable = retryable;
	}

	public static PushResult success(String messageId) {
		return new PushResult(true, messageId, null, null, false);
	}

	public static PushResult failure(String errorCode, String errorMessage, boolean retryable) {
		return new PushResult(false, null, errorCode, errorMessage, retryable);
	}

	public boolean isSuccess() {
		return success;
	}

	public String getMessageId() {
		return messageId;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public boolean isRetryable() {
		return retryable;
	}
}
