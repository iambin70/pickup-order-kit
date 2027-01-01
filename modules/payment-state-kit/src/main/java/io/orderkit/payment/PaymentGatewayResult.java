package io.orderkit.payment;

public final class PaymentGatewayResult {

	private final boolean success;
	private final String transactionId;
	private final String errorCode;
	private final String errorMessage;

	private PaymentGatewayResult(boolean success, String transactionId, String errorCode, String errorMessage) {
		this.success = success;
		this.transactionId = transactionId;
		this.errorCode = errorCode;
		this.errorMessage = errorMessage;
	}

	public static PaymentGatewayResult success(String transactionId) {
		return new PaymentGatewayResult(true, transactionId, null, null);
	}

	public static PaymentGatewayResult failure(String errorCode, String errorMessage) {
		return new PaymentGatewayResult(false, null, errorCode, errorMessage);
	}

	public boolean isSuccess() {
		return success;
	}

	public String getTransactionId() {
		return transactionId;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public String getErrorMessage() {
		return errorMessage;
	}
}
