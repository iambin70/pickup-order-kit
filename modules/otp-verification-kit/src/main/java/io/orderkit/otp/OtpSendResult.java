package io.orderkit.otp;

public final class OtpSendResult {

	private final boolean sent;
	private final boolean cooldown;
	private final long retryAfterMillis;
	private final String errorCode;

	private OtpSendResult(boolean sent, boolean cooldown, long retryAfterMillis, String errorCode) {
		this.sent = sent;
		this.cooldown = cooldown;
		this.retryAfterMillis = retryAfterMillis;
		this.errorCode = errorCode;
	}

	public static OtpSendResult sent() {
		return new OtpSendResult(true, false, 0L, null);
	}

	public static OtpSendResult cooldown(long retryAfterMillis) {
		return new OtpSendResult(false, true, retryAfterMillis, "COOLDOWN");
	}

	public static OtpSendResult failed(String errorCode) {
		return new OtpSendResult(false, false, 0L, errorCode);
	}

	public boolean isSent() {
		return sent;
	}

	public boolean isCooldown() {
		return cooldown;
	}

	public long getRetryAfterMillis() {
		return retryAfterMillis;
	}

	public String getErrorCode() {
		return errorCode;
	}
}
