package io.orderkit.point;

public class PointException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final String errorCode;

	public PointException(String errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public String getErrorCode() {
		return errorCode;
	}
}
