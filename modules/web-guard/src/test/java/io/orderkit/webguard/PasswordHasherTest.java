package io.orderkit.webguard;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public class PasswordHasherTest {

	private static final PasswordHasher FAST = new PasswordHasher(1000, 16, 256);

	@Test
	public void hashesAndMatchesPassword() {
		String encoded = FAST.hash("correct horse battery staple");

		assertTrue(encoded.startsWith("pbkdf2$1000$"));
		assertTrue(FAST.matches("correct horse battery staple", encoded));
		assertFalse(FAST.matches("wrong password", encoded));
	}

	@Test
	public void usesRandomSaltPerHash() {
		String first = FAST.hash("same-password");
		String second = FAST.hash("same-password");

		assertNotEquals(first, second);
		assertTrue(FAST.matches("same-password", first));
		assertTrue(FAST.matches("same-password", second));
	}

	@Test
	public void rejectsTamperedHash() {
		String encoded = FAST.hash("password");
		String tampered = encoded.substring(0, encoded.length() - 2) + "AA";
		assertFalse(FAST.matches("password", tampered));
	}

}
