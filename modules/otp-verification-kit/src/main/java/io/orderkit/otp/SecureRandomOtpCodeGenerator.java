package io.orderkit.otp;

import java.security.SecureRandom;

/**
 * SecureRandom 기반 숫자 인증번호 생성기. 앞자리 0을 유지한다.
 */
public class SecureRandomOtpCodeGenerator implements OtpCodeGenerator {

	private final int digits;
	private final int bound;
	private final SecureRandom random = new SecureRandom();

	public SecureRandomOtpCodeGenerator() {
		this(6);
	}

	public SecureRandomOtpCodeGenerator(int digits) {
		if (digits < 4 || digits > 9) {
			throw new IllegalArgumentException("digits must be between 4 and 9");
		}
		this.digits = digits;
		int value = 1;
		for (int i = 0; i < digits; i++) {
			value *= 10;
		}
		this.bound = value;
	}

	@Override
	public String generate() {
		int number = random.nextInt(bound);
		StringBuilder sb = new StringBuilder(digits);
		String raw = Integer.toString(number);
		for (int i = raw.length(); i < digits; i++) {
			sb.append('0');
		}
		return sb.append(raw).toString();
	}
}
