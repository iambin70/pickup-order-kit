package io.orderkit.upload;

import java.io.IOException;

public class ImageUploadService {

	private final ImageValidator validator;
	private final FileStorage storage;

	public ImageUploadService(ImageValidator validator, FileStorage storage) {
		if (validator == null || storage == null) {
			throw new IllegalArgumentException("validator and storage must not be null");
		}
		this.validator = validator;
		this.storage = storage;
	}

	public UploadResult upload(String originalFilename, byte[] content, String declaredContentType) {
		ValidationResult validation = validator.validate(originalFilename, content, declaredContentType);
		if (!validation.isValid()) {
			return UploadResult.invalid(validation.getErrorCode());
		}
		try {
			StoredFile stored = storage.store(content, validation.getExtension());
			return UploadResult.success(stored, validation.getContentType(),
					validation.getWidth(), validation.getHeight());
		} catch (IOException e) {
			return UploadResult.invalid("STORAGE_FAILED");
		}
	}
}
