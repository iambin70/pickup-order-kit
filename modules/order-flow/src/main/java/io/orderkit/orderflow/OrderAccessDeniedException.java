package io.orderkit.orderflow;

public class OrderAccessDeniedException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public OrderAccessDeniedException(String message) {
		super(message);
	}
}
