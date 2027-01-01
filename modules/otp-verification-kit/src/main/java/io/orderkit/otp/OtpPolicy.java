package io.orderkit.otp;

public final class OtpPolicy {

	public static final long DEFAULT_CODE_TTL_MILLIS = 3L * 60L * 1000L;
	public static final int DEFAULT_MAX_ATTEMPTS = 5;
	public static final long DEFAULT_RESEND_COOLDOWN_MILLIS = 30L * 1000L;

	private final long codeTtlMillis;
	private final int maxAttempts;
	private final long resendCooldownMillis;

	public OtpPolicy() {
		this(DEFAULT_CODE_TTL_MILLIS, DEFAULT_MAX_ATTEMPTS, DEFAULT_RESEND_COOLDOWN_MILLIS);
	}

	public OtpPolicy(long codeTtlMillis, int maxAttempts, long resendCooldownMillis) {
		if (codeTtlMillis <= 0) {
			throw new IllegalArgumentException("codeTtlMillis must be positive");
		}
		if (maxAttempts < 1) {
			throw new IllegalArgumentException("maxAttempts must be positive");
		}
		if (resendCooldownMillis < 0) {
			throw new IllegalArgumentException("resendCooldownMillis must not be negative");
		}
		this.codeTtlMillis = codeTtlMillis;
		this.maxAttempts = maxAttempts;
		this.resendCooldownMillis = resendCooldownMillis;
	}

	public long getCodeTtlMillis() {
		return codeTtlMillis;
	}

	public int getMaxAttempts() {
		return maxAttempts;
	}

	public long getResendCooldownMillis() {
		return resendCooldownMillis;
	}
}
