package io.orderkit.payment;

public class PaymentException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final String errorCode;

	public PaymentException(String errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public String getErrorCode() {
		return errorCode;
	}
}
