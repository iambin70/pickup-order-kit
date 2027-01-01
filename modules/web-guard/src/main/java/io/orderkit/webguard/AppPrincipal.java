package io.orderkit.webguard;

/**
 * 서명 토큰 검증에 성공한 요청 주체.
 */
public final class AppPrincipal {

	private final String subject;
	private final long issuedAtMillis;
	private final long expiresAtMillis;

	public AppPrincipal(String subject, long issuedAtMillis, long expiresAtMillis) {
		this.subject = subject;
		this.issuedAtMillis = issuedAtMillis;
		this.expiresAtMillis = expiresAtMillis;
	}

	public String getSubject() {
		return subject;
	}

	public long getIssuedAtMillis() {
		return issuedAtMillis;
	}

	public long getExpiresAtMillis() {
		return expiresAtMillis;
	}

	@Override
	public String toString() {
		return "AppPrincipal{subject='" + subject + "', issuedAtMillis=" + issuedAtMillis
				+ ", expiresAtMillis=" + expiresAtMillis + "}";
	}
}
