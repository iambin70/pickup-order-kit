package io.orderkit.upload;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class ImageUploadServiceTest {

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private File baseDir;
	private LocalFileStorage storage;
	private ImageUploadService service;

	@Before
	public void setUp() throws Exception {
		baseDir = new File(temporaryFolder.getRoot(), "uploads");
		storage = new LocalFileStorage(baseDir);
		service = new ImageUploadService(new ImageValidator(), storage);
	}

	@Test
	public void validatesAndStoresWithGeneratedName() throws Exception {
		byte[] png = ImageBytes.png(7, 3);

		UploadResult result = service.upload("my photo.png", png, "image/png");

		assertTrue(result.isValid());
		assertEquals("image/png", result.getContentType());
		assertEquals(7, result.getWidth());
		assertEquals(3, result.getHeight());
		String storedName = result.getFile().getStoredName();
		assertTrue(storedName.endsWith(".png"));
		assertFalse(storedName.contains("my"));
		File stored = new File(baseDir, storedName);
		assertTrue(stored.exists());
		byte[] bytes = java.nio.file.Files.readAllBytes(stored.toPath());
		assertArrayEquals(png, bytes);
	}

	@Test
	public void doesNotStoreRejectedUpload() {
		UploadResult result = service.upload("../evil.png", ImageBytes.png(4, 4), "image/png");

		assertFalse(result.isValid());
		assertEquals("INVALID_FILENAME", result.getErrorCode());
		assertFalse(baseDir.exists() && baseDir.list().length > 0);
	}

	@Test
	public void storageRejectsTraversalNamesAndExtensions() throws Exception {
		assertEquals("invalid extension", expectIllegalArgument(storage, "../evil"));
		assertEquals("invalid stored name", expectIllegalStoredName("../outside.png"));
	}

	private static String expectIllegalArgument(LocalFileStorage storage, String extension) throws Exception {
		try {
			storage.store(new byte[] { 1 }, extension);
			throw new AssertionError("expected IllegalArgumentException");
		} catch (IllegalArgumentException e) {
			return e.getMessage();
		}
	}

	private static String expectIllegalStoredName(String name) throws Exception {
		LocalFileStorage storage = new LocalFileStorage(new java.io.File("target/tmp-uploads"));
		try {
			storage.resolve(name);
			throw new AssertionError("expected IllegalArgumentException");
		} catch (IllegalArgumentException e) {
			return e.getMessage();
		}
	}
}
