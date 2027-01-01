package io.orderkit.webguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Test;

public class AppTokenServiceTest {

	private static final String SECRET = "0123456789abcdef0123456789abcdef";
	private static final long START = 1000000L;

	private MutableTimeSource timeSource;
	private AppTokenService service;

	@Before
	public void setUp() {
		timeSource = new MutableTimeSource(START);
		service = new AppTokenService(SECRET, timeSource);
	}

	@Test
	public void issuesAndVerifiesToken() {
		String token = service.issue("customer-1", 3600);

		AppPrincipal principal = service.verify(token);

		assertNotNull(principal);
		assertEquals("customer-1", principal.getSubject());
		assertEquals(START, principal.getIssuedAtMillis());
		assertEquals(START + 3600000L, principal.getExpiresAtMillis());
		assertTrue(token.indexOf('.') > 0);
		assertTrue(token.indexOf('=') < 0);
	}

	@Test
	public void rejectsExpiredToken() {
		String token = service.issue("customer-1", 60);
		timeSource.advance(59999L);
		assertNotNull(service.verify(token));
		timeSource.advance(1L);
		assertNull(service.verify(token));
	}

	@Test
	public void rejectsTamperedPayloadOrSignature() {
		String token = service.issue("customer-1", 60);
		int dot = token.indexOf('.');
		String payload = token.substring(0, dot);
		String signature = token.substring(dot + 1);

		char flippedPayload = payload.charAt(0) == 'A' ? 'B' : 'A';
		assertNull(service.verify(flippedPayload + payload.substring(1) + "." + signature));

		char flippedSignature = signature.charAt(signature.length() - 1) == 'A' ? 'B' : 'A';
		assertNull(service.verify(payload + "." + signature.substring(0, signature.length() - 1) + flippedSignature));
	}

}
