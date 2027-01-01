package io.orderkit.webguard;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class SlidingWindowRateLimiterTest {

	private MutableTimeSource timeSource;
	private SlidingWindowRateLimiter limiter;

	@Before
	public void setUp() {
		timeSource = new MutableTimeSource(1000000L);
		limiter = new SlidingWindowRateLimiter(10000, timeSource);
	}

	@Test
	public void allowsUpToLimitWithinWindow() {
		assertTrue(limiter.tryAcquire("ip-1", 2, 1000L));
		assertTrue(limiter.tryAcquire("ip-1", 2, 1000L));
		assertFalse(limiter.tryAcquire("ip-1", 2, 1000L));
	}

	@Test
	public void slidingWindowKeepsPartialHistory() {
		limiter.tryAcquire("ip-1", 2, 1000L);
		timeSource.advance(600L);
		limiter.tryAcquire("ip-1", 2, 1000L);
		assertFalse(limiter.tryAcquire("ip-1", 2, 1000L));

		timeSource.advance(400L);
		// 첫 요청은 윈도 밖으로 나갔고 두 번째 요청만 남아 있다.
		assertTrue(limiter.tryAcquire("ip-1", 2, 1000L));
		assertFalse(limiter.tryAcquire("ip-1", 2, 1000L));
	}

	@Test
	public void cleanupRemovesExpiredWindows() {
		SlidingWindowRateLimiter small = new SlidingWindowRateLimiter(2, timeSource);
		small.tryAcquire("a", 1, 100L);
		small.tryAcquire("b", 1, 100L);
		timeSource.advance(200L);
		small.tryAcquire("c", 1, 100L);

		assertTrue(small.tryAcquire("c", 1, 100L) == false);
		assertTrue(small.tryAcquire("a", 1, 100L));
	}
}
