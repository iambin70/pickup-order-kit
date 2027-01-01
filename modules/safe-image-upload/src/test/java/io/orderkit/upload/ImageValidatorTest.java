package io.orderkit.upload;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

public class ImageValidatorTest {

	private final ImageValidator validator = new ImageValidator();

	@Test
	public void acceptsValidPngJpegAndGif() {
		ValidationResult png = validator.validate("photo.png", ImageBytes.png(10, 8), "image/png");
		assertTrue(png.isValid());
		assertEquals("png", png.getExtension());
		assertEquals("image/png", png.getContentType());
		assertEquals(10, png.getWidth());
		assertEquals(8, png.getHeight());

		ValidationResult jpeg = validator.validate("photo.JPG", ImageBytes.jpeg(12, 9), "image/jpeg");
		assertTrue(jpeg.isValid());
		assertEquals("jpg", jpeg.getExtension());
		assertEquals("image/jpeg", jpeg.getContentType());

		ValidationResult gif = validator.validate("anim.gif", ImageBytes.gif(6, 5), null);
		assertTrue(gif.isValid());
		assertEquals("gif", gif.getExtension());
	}

	@Test
	public void rejectsUnsafeFilenames() {
		byte[] png = ImageBytes.png(4, 4);
		assertEquals("INVALID_FILENAME", validator.validate("../secret.png", png, "image/png").getErrorCode());
		assertEquals("INVALID_FILENAME", validator.validate("..\\secret.png", png, "image/png").getErrorCode());
		assertEquals("INVALID_FILENAME", validator.validate("sub/dir/photo.png", png, "image/png").getErrorCode());
		assertEquals("INVALID_FILENAME", validator.validate("a..png", png, "image/png").getErrorCode());
		assertEquals("INVALID_FILENAME", validator.validate("bad\nname.png", png, "image/png").getErrorCode());
		assertEquals("INVALID_FILENAME", validator.validate(null, png, "image/png").getErrorCode());
		assertEquals("INVALID_FILENAME", validator.validate("   ", png, "image/png").getErrorCode());
	}

	@Test
	public void detectsRealFormatInsteadOfTrustingExtension() {
		byte[] png = ImageBytes.png(4, 4);
		assertEquals("EXTENSION_MISMATCH", validator.validate("photo.jpg", png, "image/jpeg").getErrorCode());
		assertEquals("NOT_AN_IMAGE",
				validator.validate("photo.png", "not an image".getBytes(), "image/png").getErrorCode());
	}

	@Test
	public void rejectsDeclaredContentTypeMismatch() {
		ValidationResult result = validator.validate("photo.png", ImageBytes.png(4, 4), "image/jpeg");

		assertFalse(result.isValid());
		assertEquals("CONTENT_TYPE_MISMATCH", result.getErrorCode());
	}

	@Test
	public void rejectsTooLargeDimensions() {
		Set<String> allowed = new HashSet<String>(Arrays.asList("png"));
		ImageValidator small = new ImageValidator(new UploadPolicy(1024 * 1024, 10, 10, allowed));

		ValidationResult result = small.validate("photo.png", ImageBytes.png(11, 5), "image/png");

		assertFalse(result.isValid());
		assertEquals("DIMENSIONS_TOO_LARGE", result.getErrorCode());
	}
}
