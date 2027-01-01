package io.orderkit.upload;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class UploadPolicy {

	public static final int DEFAULT_MAX_BYTES = 5 * 1024 * 1024;
	public static final int DEFAULT_MAX_WIDTH = 8000;
	public static final int DEFAULT_MAX_HEIGHT = 8000;

	private final int maxBytes;
	private final int maxWidth;
	private final int maxHeight;
	private final Set<String> allowedExtensions;

	public UploadPolicy() {
		this(DEFAULT_MAX_BYTES, DEFAULT_MAX_WIDTH, DEFAULT_MAX_HEIGHT,
				new HashSet<String>(Arrays.asList("jpg", "jpeg", "png", "gif")));
	}

	public UploadPolicy(int maxBytes, int maxWidth, int maxHeight, Set<String> allowedExtensions) {
		if (maxBytes < 1) {
			throw new IllegalArgumentException("maxBytes must be positive");
		}
		if (maxWidth < 1 || maxHeight < 1) {
			throw new IllegalArgumentException("dimension limits must be positive");
		}
		if (allowedExtensions == null || allowedExtensions.isEmpty()) {
			throw new IllegalArgumentException("allowedExtensions must not be empty");
		}
		Set<String> normalized = new HashSet<String>();
		for (String extension : allowedExtensions) {
			if (extension != null && extension.trim().length() > 0) {
				normalized.add(extension.trim().toLowerCase(Locale.ENGLISH));
			}
		}
		this.maxBytes = maxBytes;
		this.maxWidth = maxWidth;
		this.maxHeight = maxHeight;
		this.allowedExtensions = Collections.unmodifiableSet(normalized);
	}

	public int getMaxBytes() {
		return maxBytes;
	}

	public int getMaxWidth() {
		return maxWidth;
	}

	public int getMaxHeight() {
		return maxHeight;
	}

	public Set<String> getAllowedExtensions() {
		return allowedExtensions;
	}

	public boolean isAllowedExtension(String extension) {
		return extension != null && allowedExtensions.contains(extension.toLowerCase(Locale.ENGLISH));
	}
}
