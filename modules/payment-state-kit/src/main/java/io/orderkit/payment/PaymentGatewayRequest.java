package io.orderkit.payment;

public final class PaymentGatewayRequest {

	private final String idempotencyKey;
	private final String orderRef;
	private final long amount;
	private final String reason;

	public PaymentGatewayRequest(String idempotencyKey, String orderRef, long amount, String reason) {
		this.idempotencyKey = idempotencyKey;
		this.orderRef = orderRef;
		this.amount = amount;
		this.reason = reason;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public String getOrderRef() {
		return orderRef;
	}

	public long getAmount() {
		return amount;
	}

	public String getReason() {
		return reason;
	}
}
