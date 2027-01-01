package io.orderkit.otp;

public class OtpDeliveryException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public OtpDeliveryException(String message, Throwable cause) {
		super(message, cause);
	}

	public OtpDeliveryException(String message) {
		super(message);
	}
}
