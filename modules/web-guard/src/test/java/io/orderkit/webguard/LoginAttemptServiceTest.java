package io.orderkit.webguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class LoginAttemptServiceTest {

	private MutableTimeSource timeSource;
	private LoginAttemptService service;

	@Before
	public void setUp() {
		timeSource = new MutableTimeSource(1000000L);
		service = new LoginAttemptService(3, 1000L, 100, timeSource);
	}

	@Test
	public void blocksAfterThresholdFailures() {
		service.loginFailed("user@example.com");
		service.loginFailed("user@example.com");
		assertFalse(service.isBlocked("user@example.com"));

		service.loginFailed("user@example.com");

		assertTrue(service.isBlocked("user@example.com"));
		assertEquals(1000L, service.remainingBlockMillis("user@example.com"));
	}

	@Test
	public void unblocksAfterBlockPeriod() {
		for (int i = 0; i < 3; i++) {
			service.loginFailed("user@example.com");
		}
		timeSource.advance(999L);
		assertTrue(service.isBlocked("user@example.com"));
		assertEquals(1L, service.remainingBlockMillis("user@example.com"));

		timeSource.advance(1L);
		assertFalse(service.isBlocked("user@example.com"));
		assertEquals(0L, service.remainingBlockMillis("user@example.com"));
	}

	@Test
	public void failedAttemptWhileBlockedDoesNotExtendBlock() {
		for (int i = 0; i < 3; i++) {
			service.loginFailed("user@example.com");
		}
		timeSource.advance(400L);
		service.loginFailed("user@example.com");
		assertEquals(600L, service.remainingBlockMillis("user@example.com"));
	}

	@Test
	public void evictsLeastRecentlyUsedEntryBeyondLimit() {
		LoginAttemptService bounded = new LoginAttemptService(5, 1000L, 2, timeSource);
		bounded.loginFailed("a");
		bounded.loginFailed("b");
		bounded.loginFailed("c");

		assertEquals(2, bounded.trackedKeyCount());
		assertFalse(bounded.isBlocked("a"));
	}

}
