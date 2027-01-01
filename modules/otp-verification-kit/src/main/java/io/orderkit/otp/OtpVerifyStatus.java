package io.orderkit.otp;

public enum OtpVerifyStatus {
	VERIFIED,
	INVALID_CODE,
	EXPIRED,
	TOO_MANY_ATTEMPTS,
	NOT_FOUND
}
