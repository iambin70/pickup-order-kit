package io.orderkit.upload;

import java.io.IOException;

public interface FileStorage {

	StoredFile store(byte[] content, String extension) throws IOException;
}
