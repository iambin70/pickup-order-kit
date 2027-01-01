package io.orderkit.upload;

public final class StoredFile {

	private final String storedName;
	private final long size;

	public StoredFile(String storedName, long size) {
		this.storedName = storedName;
		this.size = size;
	}

	public String getStoredName() {
		return storedName;
	}

	public long getSize() {
		return size;
	}
}
