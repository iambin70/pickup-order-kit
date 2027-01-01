package io.orderkit.orderflow;

public final class OrderFlowResult {

	private final Long orderId;
	private final OrderStatus status;
	private final boolean replayed;

	public OrderFlowResult(Long orderId, OrderStatus status, boolean replayed) {
		this.orderId = orderId;
		this.status = status;
		this.replayed = replayed;
	}

	public Long getOrderId() {
		return orderId;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public boolean isReplayed() {
		return replayed;
	}
}
