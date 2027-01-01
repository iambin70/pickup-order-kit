package io.orderkit.upload;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * 업로드 이미지 검증기.
 *
 * - 파일명에 경로 구분자, "..", 제어 문자를 허용하지 않는다.
 * - 확장자 허용 목록을 먼저 확인한 뒤 ImageIO 리더로 실제 포맷과 크기를 판별한다.
 * - 확장자와 실제 포맷, 선언된 Content-Type과 실제 포맷이 일치해야 한다.
 * - 픽셀 크기 한도로 과도하게 큰 이미지 헤더를 거부한다.
 */
public class ImageValidator {

	private final UploadPolicy policy;

	public ImageValidator() {
		this(new UploadPolicy());
	}

	public ImageValidator(UploadPolicy policy) {
		if (policy == null) {
			throw new IllegalArgumentException("policy must not be null");
		}
		this.policy = policy;
	}

	public ValidationResult validate(String originalFilename, byte[] content, String declaredContentType) {
		if (!isSafeFilename(originalFilename)) {
			return ValidationResult.invalid("INVALID_FILENAME");
		}
		String inputExtension = extractExtension(originalFilename);
		if (inputExtension == null || !policy.isAllowedExtension(inputExtension)) {
			return ValidationResult.invalid("UNSUPPORTED_EXTENSION");
		}
		if (content == null || content.length == 0) {
			return ValidationResult.invalid("EMPTY_FILE");
		}
		if (content.length > policy.getMaxBytes()) {
			return ValidationResult.invalid("FILE_TOO_LARGE");
		}

		String detectedFormat;
		int width;
		int height;
		ImageInputStream input = null;
		ImageReader reader = null;
		try {
			input = ImageIO.createImageInputStream(new ByteArrayInputStream(content));
			if (input == null) {
				return ValidationResult.invalid("NOT_AN_IMAGE");
			}
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) {
				return ValidationResult.invalid("NOT_AN_IMAGE");
			}
			reader = readers.next();
			reader.setInput(input, true, true);
			detectedFormat = reader.getFormatName().toLowerCase(Locale.ENGLISH);
			width = reader.getWidth(0);
			height = reader.getHeight(0);
		} catch (IOException e) {
			return ValidationResult.invalid("NOT_AN_IMAGE");
		} catch (RuntimeException e) {
			return ValidationResult.invalid("NOT_AN_IMAGE");
		} finally {
			if (reader != null) {
				reader.dispose();
			}
			if (input != null) {
				try {
					input.close();
				} catch (IOException ignored) {
				}
			}
		}

		String detectedExtension = extensionForFormat(detectedFormat);
		String detectedContentType = contentTypeForFormat(detectedFormat);
		if (detectedExtension == null) {
			return ValidationResult.invalid("NOT_AN_IMAGE");
		}
		if (!normalizeExtension(inputExtension).equals(detectedExtension)) {
			return ValidationResult.invalid("EXTENSION_MISMATCH");
		}
		if (!isContentTypeCompatible(declaredContentType, detectedContentType)) {
			return ValidationResult.invalid("CONTENT_TYPE_MISMATCH");
		}
		if (width <= 0 || height <= 0 || width > policy.getMaxWidth() || height > policy.getMaxHeight()) {
			return ValidationResult.invalid("DIMENSIONS_TOO_LARGE");
		}
		return ValidationResult.valid(detectedExtension, detectedContentType, width, height, content.length);
	}

	private static boolean isSafeFilename(String filename) {
		if (filename == null) {
			return false;
		}
		String trimmed = filename.trim();
		if (trimmed.length() == 0 || trimmed.length() > 255) {
			return false;
		}
		if (trimmed.indexOf('/') >= 0 || trimmed.indexOf('\\') >= 0 || trimmed.indexOf("..") >= 0) {
			return false;
		}
		for (int i = 0; i < trimmed.length(); i++) {
			char c = trimmed.charAt(i);
			if (c < 0x20 || c == 0x7f) {
				return false;
			}
		}
		return true;
	}

	private static String extractExtension(String filename) {
		String trimmed = filename.trim();
		int dot = trimmed.lastIndexOf('.');
		if (dot <= 0 || dot == trimmed.length() - 1) {
			return null;
		}
		String extension = trimmed.substring(dot + 1).toLowerCase(Locale.ENGLISH);
		if (!extension.matches("[a-z0-9]{1,10}")) {
			return null;
		}
		return extension;
	}

	private static String normalizeExtension(String extension) {
		return "jpeg".equals(extension) ? "jpg" : extension;
	}

	private static String extensionForFormat(String format) {
		if ("jpeg".equals(format) || "jpg".equals(format)) {
			return "jpg";
		}
		if ("png".equals(format)) {
			return "png";
		}
		if ("gif".equals(format)) {
			return "gif";
		}
		return null;
	}

	private static String contentTypeForFormat(String format) {
		if ("jpeg".equals(format) || "jpg".equals(format)) {
			return "image/jpeg";
		}
		if ("png".equals(format)) {
			return "image/png";
		}
		if ("gif".equals(format)) {
			return "image/gif";
		}
		return null;
	}

	private static boolean isContentTypeCompatible(String declaredContentType, String detectedContentType) {
		if (declaredContentType == null || declaredContentType.trim().length() == 0) {
			return true;
		}
		String base = declaredContentType.trim().toLowerCase(Locale.ENGLISH);
		int semicolon = base.indexOf(';');
		if (semicolon >= 0) {
			base = base.substring(0, semicolon).trim();
		}
		if ("application/octet-stream".equals(base)) {
			return true;
		}
		return detectedContentType.equals(base);
	}

	public UploadPolicy getPolicy() {
		return policy;
	}
}
