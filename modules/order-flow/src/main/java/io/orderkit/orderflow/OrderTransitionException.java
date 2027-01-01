package io.orderkit.orderflow;

public class OrderTransitionException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public OrderTransitionException(String message) {
		super(message);
	}
}
