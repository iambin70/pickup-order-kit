package io.orderkit.webguard;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC-SHA256 서명 토큰 발급/검증.
 *
 * 토큰 형식: base64url(subject|issuedAtMillis|expiresAtMillis).base64url(HMAC-SHA256)
 * 서버 세션 없이 서명과 만료 시각만으로 요청 주체를 확인한다.
 */
public class AppTokenService {

	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private static final char SEPARATOR = '|';
	private static final int MIN_SECRET_BYTES = 16;
	private static final int MAX_SUBJECT_LENGTH = 200;

	private final byte[] secret;
	private final TimeSource timeSource;

	public AppTokenService(String secret) {
		this(secret, TimeSource.SYSTEM);
	}

	public AppTokenService(String secret, TimeSource timeSource) {
		if (secret == null) {
			throw new IllegalArgumentException("secret must not be null");
		}
		byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (secretBytes.length < MIN_SECRET_BYTES) {
			throw new IllegalArgumentException("secret must be at least " + MIN_SECRET_BYTES + " bytes");
		}
		if (timeSource == null) {
			throw new IllegalArgumentException("timeSource must not be null");
		}
		this.secret = secretBytes;
		this.timeSource = timeSource;
	}

	/**
	 * @param subject 토큰 주체(회원 식별자 등). '|' 문자를 포함할 수 없다.
	 * @param ttlSeconds 토큰 유효 기간(초). 양수여야 한다.
	 */
	public String issue(String subject, long ttlSeconds) {
		if (subject == null) {
			throw new IllegalArgumentException("subject must not be null");
		}
		String normalized = subject.trim();
		if (normalized.length() == 0) {
			throw new IllegalArgumentException("subject must not be empty");
		}
		if (normalized.length() > MAX_SUBJECT_LENGTH) {
			throw new IllegalArgumentException("subject is too long");
		}
		if (normalized.indexOf(SEPARATOR) >= 0) {
			throw new IllegalArgumentException("subject must not contain '|'");
		}
		if (ttlSeconds <= 0) {
			throw new IllegalArgumentException("ttlSeconds must be positive");
		}
		if (ttlSeconds > Long.MAX_VALUE / 1000L) {
			throw new IllegalArgumentException("ttlSeconds is too large");
		}
		long now = timeSource.currentTimeMillis();
		long expiresAt = now + ttlSeconds * 1000L;
		String payload = normalized + SEPARATOR + now + SEPARATOR + expiresAt;
		String encodedPayload = Base64Url.encode(payload.getBytes(StandardCharsets.UTF_8));
		String encodedSignature = Base64Url.encode(sign(encodedPayload));
		return encodedPayload + "." + encodedSignature;
	}

	/**
	 * 서명과 만료를 검증한다. 실패하면 null을 반환한다.
	 */
	public AppPrincipal verify(String token) {
		if (token == null) {
			return null;
		}
		String trimmed = token.trim();
		int dot = trimmed.indexOf('.');
		if (dot <= 0 || dot == trimmed.length() - 1 || dot != trimmed.lastIndexOf('.')) {
			return null;
		}
		String encodedPayload = trimmed.substring(0, dot);
		String encodedSignature = trimmed.substring(dot + 1);

		byte[] providedSignature;
		try {
			providedSignature = Base64Url.decode(encodedSignature);
		} catch (IllegalArgumentException e) {
			return null;
		}
		byte[] expectedSignature = sign(encodedPayload);
		if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
			return null;
		}

		String payload;
		try {
			payload = new String(Base64Url.decode(encodedPayload), StandardCharsets.UTF_8);
		} catch (IllegalArgumentException e) {
			return null;
		}
		String[] parts = payload.split("\\|", -1);
		if (parts.length != 3) {
			return null;
		}
		if (parts[0].length() == 0 || parts[0].length() > MAX_SUBJECT_LENGTH) {
			return null;
		}
		long issuedAt;
		long expiresAt;
		try {
			issuedAt = Long.parseLong(parts[1]);
			expiresAt = Long.parseLong(parts[2]);
		} catch (NumberFormatException e) {
			return null;
		}
		if (expiresAt <= issuedAt) {
			return null;
		}
		if (timeSource.currentTimeMillis() >= expiresAt) {
			return null;
		}
		return new AppPrincipal(parts[0], issuedAt, expiresAt);
	}

	private byte[] sign(String encodedPayload) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
			return mac.doFinal(encodedPayload.getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HMAC is not available", e);
		}
	}
}
