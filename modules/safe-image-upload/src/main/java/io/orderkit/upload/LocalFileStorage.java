package io.orderkit.upload;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

import org.apache.commons.io.FileUtils;

/**
 * 로컬 디렉터리 저장소.
 *
 * - 원본 파일명을 사용하지 않고 UUID로 새 이름을 만든다.
 * - 저장 경로를 정규화한 뒤 기준 디렉터리 하위인지 다시 확인한다(경로 조작 방어).
 * - 같은 이름의 파일을 덮어쓰지 않는다.
 */
public class LocalFileStorage implements FileStorage {

	private final File baseDirectory;

	public LocalFileStorage(File baseDirectory) {
		if (baseDirectory == null) {
			throw new IllegalArgumentException("baseDirectory must not be null");
		}
		this.baseDirectory = baseDirectory;
	}

	@Override
	public StoredFile store(byte[] content, String extension) throws IOException {
		if (content == null) {
			throw new IllegalArgumentException("content must not be null");
		}
		String ext = extension == null ? "" : extension.trim().toLowerCase(Locale.ENGLISH);
		if (!ext.matches("[a-z0-9]{1,10}")) {
			throw new IllegalArgumentException("invalid extension");
		}
		if (!baseDirectory.exists() && !baseDirectory.mkdirs()) {
			throw new IOException("cannot create base directory");
		}
		File canonicalBase = baseDirectory.getCanonicalFile();
		String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
		File target = new File(canonicalBase, storedName).getCanonicalFile();
		if (!target.getPath().startsWith(canonicalBase.getPath() + File.separator)) {
			throw new IOException("resolved path escapes base directory");
		}
		if (target.exists()) {
			throw new IOException("stored file already exists");
		}
		FileUtils.writeByteArrayToFile(target, content);
		return new StoredFile(storedName, content.length);
	}

	public File resolve(String storedName) throws IOException {
		if (storedName == null || storedName.indexOf('/') >= 0 || storedName.indexOf('\\') >= 0
				|| storedName.indexOf("..") >= 0) {
			throw new IllegalArgumentException("invalid stored name");
		}
		File canonicalBase = baseDirectory.getCanonicalFile();
		File target = new File(canonicalBase, storedName).getCanonicalFile();
		if (!target.getPath().startsWith(canonicalBase.getPath() + File.separator)) {
			throw new IOException("resolved path escapes base directory");
		}
		return target;
	}
}
