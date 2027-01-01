package io.orderkit.upload;

public final class ValidationResult {

	private final boolean valid;
	private final String errorCode;
	private final String extension;
	private final String contentType;
	private final int width;
	private final int height;
	private final long size;

	private ValidationResult(boolean valid, String errorCode, String extension, String contentType,
			int width, int height, long size) {
		this.valid = valid;
		this.errorCode = errorCode;
		this.extension = extension;
		this.contentType = contentType;
		this.width = width;
		this.height = height;
		this.size = size;
	}

	static ValidationResult valid(String extension, String contentType, int width, int height, long size) {
		return new ValidationResult(true, null, extension, contentType, width, height, size);
	}

	static ValidationResult invalid(String errorCode) {
		return new ValidationResult(false, errorCode, null, null, 0, 0, 0L);
	}

	public boolean isValid() {
		return valid;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public String getExtension() {
		return extension;
	}

	public String getContentType() {
		return contentType;
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public long getSize() {
		return size;
	}
}
