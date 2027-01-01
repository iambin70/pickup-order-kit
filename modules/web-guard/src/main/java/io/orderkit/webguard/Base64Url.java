package io.orderkit.webguard;

/**
 * 패딩 없는 URL 안전 Base64 인코더/디코더. 자바 7에는 java.util.Base64가 없어 직접 구현한다.
 */
public final class Base64Url {

	private static final char[] ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".toCharArray();
	private static final int[] LOOKUP = new int[128];

	static {
		for (int i = 0; i < LOOKUP.length; i++) {
			LOOKUP[i] = -1;
		}
		for (int i = 0; i < ALPHABET.length; i++) {
			LOOKUP[ALPHABET[i]] = i;
		}
	}

	private Base64Url() {
	}

	public static String encode(byte[] data) {
		if (data == null) {
			throw new IllegalArgumentException("data must not be null");
		}
		StringBuilder sb = new StringBuilder(((data.length + 2) / 3) * 4);
		int i = 0;
		while (i + 3 <= data.length) {
			int n = ((data[i] & 0xff) << 16) | ((data[i + 1] & 0xff) << 8) | (data[i + 2] & 0xff);
			sb.append(ALPHABET[(n >>> 18) & 63]);
			sb.append(ALPHABET[(n >>> 12) & 63]);
			sb.append(ALPHABET[(n >>> 6) & 63]);
			sb.append(ALPHABET[n & 63]);
			i += 3;
		}
		int remaining = data.length - i;
		if (remaining == 1) {
			int n = (data[i] & 0xff) << 16;
			sb.append(ALPHABET[(n >>> 18) & 63]);
			sb.append(ALPHABET[(n >>> 12) & 63]);
		} else if (remaining == 2) {
			int n = ((data[i] & 0xff) << 16) | ((data[i + 1] & 0xff) << 8);
			sb.append(ALPHABET[(n >>> 18) & 63]);
			sb.append(ALPHABET[(n >>> 12) & 63]);
			sb.append(ALPHABET[(n >>> 6) & 63]);
		}
		return sb.toString();
	}

	public static byte[] decode(String text) {
		if (text == null) {
			throw new IllegalArgumentException("text must not be null");
		}
		int len = text.length();
		if (len % 4 == 1) {
			throw new IllegalArgumentException("invalid base64url length");
		}
		int fullGroups = len / 4;
		int rem = len % 4;
		int outLen = fullGroups * 3 + (rem == 2 ? 1 : (rem == 3 ? 2 : 0));
		byte[] out = new byte[outLen];
		int oi = 0;
		int i = 0;
		while (i + 4 <= len) {
			int a = valueOf(text.charAt(i));
			int b = valueOf(text.charAt(i + 1));
			int c = valueOf(text.charAt(i + 2));
			int d = valueOf(text.charAt(i + 3));
			int n = (a << 18) | (b << 12) | (c << 6) | d;
			out[oi++] = (byte) (n >>> 16);
			out[oi++] = (byte) (n >>> 8);
			out[oi++] = (byte) n;
			i += 4;
		}
		if (rem == 2) {
			int a = valueOf(text.charAt(i));
			int b = valueOf(text.charAt(i + 1));
			if ((b & 0x0f) != 0) {
				throw new IllegalArgumentException("invalid base64url padding bits");
			}
			out[oi++] = (byte) ((a << 2) | (b >>> 4));
		} else if (rem == 3) {
			int a = valueOf(text.charAt(i));
			int b = valueOf(text.charAt(i + 1));
			int c = valueOf(text.charAt(i + 2));
			if ((c & 0x03) != 0) {
				throw new IllegalArgumentException("invalid base64url padding bits");
			}
			out[oi++] = (byte) ((a << 2) | (b >>> 4));
			out[oi++] = (byte) (((b & 0x0f) << 4) | (c >>> 2));
		}
		return out;
	}

	private static int valueOf(char c) {
		if (c >= 128 || LOOKUP[c] < 0) {
			throw new IllegalArgumentException("invalid base64url character");
		}
		return LOOKUP[c];
	}
}
