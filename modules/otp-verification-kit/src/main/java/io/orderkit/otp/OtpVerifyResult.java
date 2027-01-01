package io.orderkit.otp;

public final class OtpVerifyResult {

	private final OtpVerifyStatus status;
	private final int remainingAttempts;

	public OtpVerifyResult(OtpVerifyStatus status, int remainingAttempts) {
		this.status = status;
		this.remainingAttempts = remainingAttempts;
	}

	public OtpVerifyStatus getStatus() {
		return status;
	}

	public int getRemainingAttempts() {
		return remainingAttempts;
	}

	public boolean isVerified() {
		return status == OtpVerifyStatus.VERIFIED;
	}
}
