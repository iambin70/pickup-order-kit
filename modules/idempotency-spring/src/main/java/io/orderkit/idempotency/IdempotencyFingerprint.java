package io.orderkit.idempotency;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 요청 지문 계산. 같은 멱등 키로 다른 요청이 오면 재사용으로 판정하기 위해 사용한다.
 */
public final class IdempotencyFingerprint {

	private static final char[] HEX = "0123456789abcdef".toCharArray();

	private IdempotencyFingerprint() {
	}

	/**
	 * 메서드, 요청 경로, 쿼리 문자열, 본문 바이트를 합쳐 SHA-256 16진수 문자열로 만든다.
	 */
	public static String compute(String method, String requestUri, String queryString, byte[] body) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			update(digest, method);
			update(digest, requestUri);
			update(digest, queryString);
			digest.update(body == null ? new byte[0] : body);
			return toHex(digest.digest());
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 is not available", e);
		}
	}

	private static void update(MessageDigest digest, String value) {
		String text = value == null ? "" : value;
		digest.update(text.getBytes(StandardCharsets.UTF_8));
		digest.update((byte) '\n');
	}

	private static String toHex(byte[] bytes) {
		char[] out = new char[bytes.length * 2];
		for (int i = 0; i < bytes.length; i++) {
			int value = bytes[i] & 0xff;
			out[i * 2] = HEX[value >>> 4];
			out[i * 2 + 1] = HEX[value & 0x0f];
		}
		return new String(out);
	}
}
