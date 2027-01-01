package io.orderkit.orderflow;

public class OrderIdempotencyConflictException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public OrderIdempotencyConflictException(String message) {
		super(message);
	}
}
