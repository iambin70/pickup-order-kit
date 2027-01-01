package io.orderkit.orderflow;

import org.springframework.context.ApplicationEvent;

public final class OrderStatusChangedEvent extends ApplicationEvent {

	private static final long serialVersionUID = 1L;

	private final Long orderId;
	private final OrderStatus fromStatus;
	private final OrderStatus toStatus;
	private final OrderCommand command;
	private final OrderActor actor;
	private final long occurredAtMillis;

	public OrderStatusChangedEvent(Long orderId, OrderStatus fromStatus, OrderStatus toStatus,
			OrderCommand command, OrderActor actor, long occurredAtMillis) {
		super(orderId);
		this.orderId = orderId;
		this.fromStatus = fromStatus;
		this.toStatus = toStatus;
		this.command = command;
		this.actor = actor;
		this.occurredAtMillis = occurredAtMillis;
	}

	public Long getOrderId() {
		return orderId;
	}

	public OrderStatus getFromStatus() {
		return fromStatus;
	}

	public OrderStatus getToStatus() {
		return toStatus;
	}

	public OrderCommand getCommand() {
		return command;
	}

	public OrderActor getActor() {
		return actor;
	}

	public long getOccurredAtMillis() {
		return occurredAtMillis;
	}
}
