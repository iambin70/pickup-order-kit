package io.orderkit.point;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = PointTestConfig.class)
public class PointServiceTest {

	@Autowired
	private PointService pointService;

	@Test
	public void replaysSameReferenceKeyWithoutApplyingTwice() {
		String owner = owner();
		pointService.earn(owner, 100, ref(owner, "EARN"), null);

		PointResult replay = pointService.earn(owner, 100, ref(owner, "EARN"), null);

		assertTrue(replay.isReplayed());
		assertEquals(100, replay.getBalance());
		assertEquals(100, pointService.balanceOf(owner));
		assertEquals(1, pointService.history(owner).size());
	}

	@Test
	public void rejectsReferenceKeyReuseWithDifferentValues() {
		final String owner = owner();
		pointService.earn(owner, 100, ref(owner, "EARN"), null);

		assertPointFails(new Callable<PointResult>() {
			@Override
			public PointResult call() {
				return pointService.earn(owner, 200, ref(owner, "EARN"), null);
			}
		}, "IDEMPOTENCY_CONFLICT");
		assertPointFails(new Callable<PointResult>() {
			@Override
			public PointResult call() {
				return pointService.spend(owner, 100, ref(owner, "EARN"), null);
			}
		}, "IDEMPOTENCY_CONFLICT");
	}

	@Test
	public void spendsPointsAndRejectsInsufficientBalance() {
		final String owner = owner();
		pointService.earn(owner, 100, ref(owner, "EARN"), null);

		PointResult spent = pointService.spend(owner, 40, ref(owner, "USE"), null);
		assertEquals(60, spent.getBalance());
		assertEquals(60, pointService.balanceOf(owner));

		assertPointFails(new Callable<PointResult>() {
			@Override
			public PointResult call() {
				return pointService.spend(owner, 61, ref(owner, "USE-2"), null);
			}
		}, "INSUFFICIENT_BALANCE");
		assertEquals(60, pointService.balanceOf(owner));
		assertEquals(2, pointService.history(owner).size());
	}

	@Test
	public void concurrentSpendsNeverGoNegative() throws Exception {
		final String owner = owner();
		pointService.earn(owner, 100, ref(owner, "CONCURRENT-EARN"), null);

		int threads = 8;
		ExecutorService executor = Executors.newFixedThreadPool(threads);
		final CountDownLatch start = new CountDownLatch(1);
		List<Future<Boolean>> futures = new ArrayList<Future<Boolean>>();
		for (int i = 0; i < threads; i++) {
			final String key = ref(owner, "CONCURRENT-SPEND-" + i);
			futures.add(executor.submit(new Callable<Boolean>() {
				@Override
				public Boolean call() throws Exception {
					start.await();
					try {
						pointService.spend(owner, 30, key, null);
						return Boolean.TRUE;
					} catch (PointException e) {
						return Boolean.FALSE;
					}
				}
			}));
		}
		start.countDown();
		int successes = 0;
		for (Future<Boolean> future : futures) {
			if (future.get(20, TimeUnit.SECONDS).booleanValue()) {
				successes++;
			}
		}
		executor.shutdownNow();

		assertEquals(3, successes);
		assertEquals(10, pointService.balanceOf(owner));
		List<PointLedgerEntry> history = pointService.history(owner);
		assertEquals(4, history.size());
		assertEquals(100, history.get(0).getBalanceAfter());
		assertEquals(10, history.get(history.size() - 1).getBalanceAfter());
	}

	private static String ref(String owner, String suffix) {
		return owner + " - " + suffix;
	}

	private static String owner() {
		return "owner-" + UUID.randomUUID().toString();
	}

	private static void assertPointFails(Callable<PointResult> action, String expectedCode) {
		try {
			action.call();
		} catch (PointException e) {
			assertEquals(expectedCode, e.getErrorCode());
			return;
		} catch (Exception e) {
			throw new AssertionError("unexpected exception", e);
		}
		throw new AssertionError("PointException not thrown: " + expectedCode);
	}
}

