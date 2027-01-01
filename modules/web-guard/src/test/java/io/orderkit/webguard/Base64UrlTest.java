package io.orderkit.webguard;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;

import org.junit.Test;

public class Base64UrlTest {

	@Test
	public void roundTripsAllRemainderLengths() {
		for (int len = 0; len <= 12; len++) {
			byte[] original = new byte[len];
			for (int i = 0; i < len; i++) {
				original[i] = (byte) (i * 37 + 11);
			}
			String encoded = Base64Url.encode(original);
			assertFalse(encoded.contains("="));
			assertFalse(encoded.contains("+"));
			assertFalse(encoded.contains("/"));
			assertArrayEquals(original, Base64Url.decode(encoded));
		}
	}

	@Test
	public void rejectsInvalidInput() {
		assertDecodeFails("A");
		assertDecodeFails("AB");
		assertDecodeFails("!!!");
		assertDecodeFails("aGVsbG8=");
	}

	private static void assertDecodeFails(String input) {
		try {
			Base64Url.decode(input);
		} catch (IllegalArgumentException expected) {
			return;
		}
		throw new AssertionError("invalid base64url accepted: " + input);
	}
}
