package io.orderkit.otp;

public final class OtpEntry {

	private final String phone;
	private final String purpose;
	private final String code;
	private final long issuedAtMillis;
	private final long expiresAtMillis;
	private final int attempts;

	public OtpEntry(String phone, String purpose, String code, long issuedAtMillis,
			long expiresAtMillis, int attempts) {
		this.phone = phone;
		this.purpose = purpose;
		this.code = code;
		this.issuedAtMillis = issuedAtMillis;
		this.expiresAtMillis = expiresAtMillis;
		this.attempts = attempts;
	}

	public OtpEntry withAttempts(int newAttempts) {
		return new OtpEntry(phone, purpose, code, issuedAtMillis, expiresAtMillis, newAttempts);
	}

	public String getPhone() {
		return phone;
	}

	public String getPurpose() {
		return purpose;
	}

	public String getCode() {
		return code;
	}

	public long getIssuedAtMillis() {
		return issuedAtMillis;
	}

	public long getExpiresAtMillis() {
		return expiresAtMillis;
	}

	public int getAttempts() {
		return attempts;
	}
}
