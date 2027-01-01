package io.orderkit.payment;

public final class PaymentResult {

	private final boolean success;
	private final String errorCode;
	private final String errorMessage;
	private final Long paymentId;
	private final PaymentStatus status;
	private final String providerTransactionId;
	private final long amount;
	private final long refundedAmount;
	private final boolean replayed;

	private PaymentResult(boolean success, String errorCode, String errorMessage, Long paymentId,
			PaymentStatus status, String providerTransactionId, long amount, long refundedAmount,
			boolean replayed) {
		this.success = success;
		this.errorCode = errorCode;
		this.errorMessage = errorMessage;
		this.paymentId = paymentId;
		this.status = status;
		this.providerTransactionId = providerTransactionId;
		this.amount = amount;
		this.refundedAmount = refundedAmount;
		this.replayed = replayed;
	}

	public static PaymentResult success(PaymentTransaction payment, boolean replayed) {
		return new PaymentResult(true, null, null, payment.getId(), payment.getStatus(),
				payment.getProviderTransactionId(), payment.getAmount(), payment.getRefundedAmount(), replayed);
	}

	public static PaymentResult failure(String errorCode, String errorMessage) {
		return new PaymentResult(false, errorCode, errorMessage, null, null, null, 0L, 0L, false);
	}

	public boolean isSuccess() {
		return success;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public Long getPaymentId() {
		return paymentId;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public String getProviderTransactionId() {
		return providerTransactionId;
	}

	public long getAmount() {
		return amount;
	}

	public long getRefundedAmount() {
		return refundedAmount;
	}

	public boolean isReplayed() {
		return replayed;
	}
}
