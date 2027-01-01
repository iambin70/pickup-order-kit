package io.orderkit.webguard;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * PBKDF2 기반 비밀번호 해시. 저장 형식: pbkdf2$iterations$saltBase64Url$hashBase64Url
 */
public class PasswordHasher {

	private static final String ALGORITHM = "PBKDF2WithHmacSHA1";
	private static final String PREFIX = "pbkdf2";
	private static final int MAX_ITERATIONS = 10000000;
	private static final SecureRandom RANDOM = new SecureRandom();

	public static final int DEFAULT_ITERATIONS = 120000;
	public static final int DEFAULT_SALT_BYTES = 16;
	public static final int DEFAULT_KEY_BITS = 256;

	private final int iterations;
	private final int saltBytes;
	private final int keyBits;

	public PasswordHasher() {
		this(DEFAULT_ITERATIONS, DEFAULT_SALT_BYTES, DEFAULT_KEY_BITS);
	}

	public PasswordHasher(int iterations, int saltBytes, int keyBits) {
		if (iterations < 1 || iterations > MAX_ITERATIONS) {
			throw new IllegalArgumentException("iterations out of range");
		}
		if (saltBytes < 8 || saltBytes > 64) {
			throw new IllegalArgumentException("saltBytes out of range");
		}
		if (keyBits < 128 || keyBits > 512 || keyBits % 8 != 0) {
			throw new IllegalArgumentException("keyBits out of range");
		}
		this.iterations = iterations;
		this.saltBytes = saltBytes;
		this.keyBits = keyBits;
	}

	public String hash(String password) {
		if (password == null) {
			throw new IllegalArgumentException("password must not be null");
		}
		byte[] salt = new byte[saltBytes];
		RANDOM.nextBytes(salt);
		byte[] derived = derive(password, salt, iterations, keyBits);
		return PREFIX + "$" + iterations + "$" + Base64Url.encode(salt) + "$" + Base64Url.encode(derived);
	}

	public boolean matches(String password, String encoded) {
		if (password == null || encoded == null) {
			return false;
		}
		String[] parts = encoded.split("\\$", -1);
		if (parts.length != 4 || !PREFIX.equals(parts[0])) {
			return false;
		}
		int encodedIterations;
		try {
			encodedIterations = Integer.parseInt(parts[1]);
		} catch (NumberFormatException e) {
			return false;
		}
		if (encodedIterations < 1 || encodedIterations > MAX_ITERATIONS) {
			return false;
		}
		byte[] salt;
		byte[] expected;
		try {
			salt = Base64Url.decode(parts[2]);
			expected = Base64Url.decode(parts[3]);
		} catch (IllegalArgumentException e) {
			return false;
		}
		if (salt.length < 8 || expected.length < 16 || expected.length > 64) {
			return false;
		}
		byte[] actual = derive(password, salt, encodedIterations, expected.length * 8);
		return MessageDigest.isEqual(expected, actual);
	}

	private static byte[] derive(String password, byte[] salt, int iterations, int keyBits) {
		PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyBits);
		try {
			SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
			return factory.generateSecret(spec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("PBKDF2 is not available", e);
		} finally {
			spec.clearPassword();
		}
	}
}
