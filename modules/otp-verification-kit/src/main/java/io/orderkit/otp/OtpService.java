package io.orderkit.otp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import io.orderkit.webguard.TimeSource;

/**
 * 인증번호 발급/검증 서비스.
 *
 * - 같은 번호로 재발송은 쿨다운 동안 거부된다.
 * - 검증 실패 횟수가 정책 한도에 도달하면 더 이상 검증할 수 없다.
 * - 검증에 성공하면 인증번호는 즉시 폐기된다(일회용).
 * - 발송에 실패하면 저장하지 않으므로 바로 재시도할 수 있다.
 */
public class OtpService {

	private final OtpStore store;
	private final OtpSender sender;
	private final OtpCodeGenerator generator;
	private final OtpPolicy policy;
	private final TimeSource timeSource;

	public OtpService(OtpStore store, OtpSender sender, OtpCodeGenerator generator,
			OtpPolicy policy, TimeSource timeSource) {
		if (store == null || sender == null || generator == null || policy == null || timeSource == null) {
			throw new IllegalArgumentException("dependencies must not be null");
		}
		this.store = store;
		this.sender = sender;
		this.generator = generator;
		this.policy = policy;
		this.timeSource = timeSource;
	}

	public synchronized OtpSendResult issue(String phone, String purpose) {
		String normalizedPhone = requireText(phone, "phone");
		String normalizedPurpose = requireText(purpose, "purpose");
		long now = timeSource.currentTimeMillis();

		OtpEntry existing = store.find(normalizedPhone);
		if (existing != null) {
			long allowedAt = existing.getIssuedAtMillis() + policy.getResendCooldownMillis();
			if (now < allowedAt) {
				return OtpSendResult.cooldown(allowedAt - now);
			}
		}

		String code = generator.generate();
		if (code == null || code.trim().length() == 0) {
			throw new IllegalStateException("generator returned an empty code");
		}
		OtpEntry entry = new OtpEntry(normalizedPhone, normalizedPurpose, code, now,
				now + policy.getCodeTtlMillis(), 0);
		try {
			sender.send(normalizedPhone, normalizedPurpose, code);
		} catch (OtpDeliveryException e) {
			return OtpSendResult.failed("DELIVERY_FAILED");
		} catch (RuntimeException e) {
			return OtpSendResult.failed("DELIVERY_FAILED");
		}
		store.save(entry);
		return OtpSendResult.sent();
	}

	public synchronized OtpVerifyResult verify(String phone, String purpose, String code) {
		String normalizedPhone = requireText(phone, "phone");
		String normalizedPurpose = requireText(purpose, "purpose");
		long now = timeSource.currentTimeMillis();

		OtpEntry entry = store.find(normalizedPhone);
		if (entry == null || !entry.getPurpose().equals(normalizedPurpose)) {
			return new OtpVerifyResult(OtpVerifyStatus.NOT_FOUND, 0);
		}
		if (now >= entry.getExpiresAtMillis()) {
			store.remove(normalizedPhone);
			return new OtpVerifyResult(OtpVerifyStatus.EXPIRED, 0);
		}
		if (entry.getAttempts() >= policy.getMaxAttempts()) {
			return new OtpVerifyResult(OtpVerifyStatus.TOO_MANY_ATTEMPTS, 0);
		}
		if (constantTimeEquals(entry.getCode(), code)) {
			store.remove(normalizedPhone);
			return new OtpVerifyResult(OtpVerifyStatus.VERIFIED, 0);
		}
		int attempts = entry.getAttempts() + 1;
		store.save(entry.withAttempts(attempts));
		int remaining = policy.getMaxAttempts() - attempts;
		if (remaining <= 0) {
			return new OtpVerifyResult(OtpVerifyStatus.TOO_MANY_ATTEMPTS, 0);
		}
		return new OtpVerifyResult(OtpVerifyStatus.INVALID_CODE, remaining);
	}

	private static String requireText(String value, String name) {
		if (value == null || value.trim().length() == 0) {
			throw new IllegalArgumentException(name + " must not be empty");
		}
		return value.trim();
	}

	private static boolean constantTimeEquals(String expected, String actual) {
		if (actual == null) {
			return false;
		}
		return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
				actual.getBytes(StandardCharsets.UTF_8));
	}
}
