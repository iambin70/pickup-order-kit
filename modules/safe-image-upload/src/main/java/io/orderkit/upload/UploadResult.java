package io.orderkit.upload;

public final class UploadResult {

	private final boolean valid;
	private final String errorCode;
	private final StoredFile file;
	private final String contentType;
	private final int width;
	private final int height;

	private UploadResult(boolean valid, String errorCode, StoredFile file, String contentType,
			int width, int height) {
		this.valid = valid;
		this.errorCode = errorCode;
		this.file = file;
		this.contentType = contentType;
		this.width = width;
		this.height = height;
	}

	static UploadResult success(StoredFile file, String contentType, int width, int height) {
		return new UploadResult(true, null, file, contentType, width, height);
	}

	static UploadResult invalid(String errorCode) {
		return new UploadResult(false, errorCode, null, null, 0, 0);
	}

	public boolean isValid() {
		return valid;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public StoredFile getFile() {
		return file;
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
}
