package io.orderkit.otp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

public class OtpServiceTest {

	private static final String PHONE = "010-1234-5678";

	private FakeTimeSource timeSource;
	private InMemoryOtpStore store;
	private RecordingSender sender;
	private QueueGenerator generator;
	private OtpService service;

	@Before
	public void setUp() {
		timeSource = new FakeTimeSource(1000000L);
		store = new InMemoryOtpStore();
		sender = new RecordingSender();
		generator = new QueueGenerator("111111", "222222", "333333");
		service = new OtpService(store, sender, generator,
				new OtpPolicy(180000L, 3, 30000L), timeSource);
	}

	@Test
	public void issuesAndVerifiesCodeOnce() {
		OtpSendResult sendResult = service.issue(PHONE, "signup");
		assertTrue(sendResult.isSent());
		assertEquals(1, sender.sentCodes.size());
		assertEquals("111111", sender.sentCodes.get(0));

		OtpVerifyResult result = service.verify(PHONE, "signup", "111111");
		assertTrue(result.isVerified());
		assertEquals(OtpVerifyStatus.NOT_FOUND, service.verify(PHONE, "signup", "111111").getStatus());
		assertEquals(0, store.size());
	}

	@Test
	public void countsFailedAttemptsAndLocksAfterMax() {
		service.issue(PHONE, "signup");

		OtpVerifyResult first = service.verify(PHONE, "signup", "000000");
		assertEquals(OtpVerifyStatus.INVALID_CODE, first.getStatus());
		assertEquals(2, first.getRemainingAttempts());

		OtpVerifyResult second = service.verify(PHONE, "signup", "000000");
		assertEquals(OtpVerifyStatus.INVALID_CODE, second.getStatus());
		assertEquals(1, second.getRemainingAttempts());

		OtpVerifyResult third = service.verify(PHONE, "signup", "000000");
		assertEquals(OtpVerifyStatus.TOO_MANY_ATTEMPTS, third.getStatus());
		assertEquals(0, third.getRemainingAttempts());

		assertEquals(OtpVerifyStatus.TOO_MANY_ATTEMPTS,
				service.verify(PHONE, "signup", "111111").getStatus());
	}

	@Test
	public void rejectsExpiredCode() {
		service.issue(PHONE, "signup");
		timeSource.advance(180000L);

		OtpVerifyResult result = service.verify(PHONE, "signup", "111111");

		assertEquals(OtpVerifyStatus.EXPIRED, result.getStatus());
		assertEquals(0, store.size());
	}

	@Test
	public void enforcesResendCooldown() {
		service.issue(PHONE, "signup");
		timeSource.advance(10000L);

		OtpSendResult blocked = service.issue(PHONE, "signup");
		assertFalse(blocked.isSent());
		assertTrue(blocked.isCooldown());
		assertEquals(20000L, blocked.getRetryAfterMillis());
		assertEquals(1, sender.sentCodes.size());

		timeSource.advance(20000L);
		OtpSendResult allowed = service.issue(PHONE, "signup");
		assertTrue(allowed.isSent());
		assertEquals(2, sender.sentCodes.size());

		assertEquals(OtpVerifyStatus.INVALID_CODE, service.verify(PHONE, "signup", "111111").getStatus());
		assertTrue(service.verify(PHONE, "signup", "222222").isVerified());
	}

	@Test
	public void deliveryFailureDoesNotConsumeCooldown() {
		service.issue(PHONE, "signup");
		service.issue(PHONE, "signup");
		timeSource.advance(30000L);

		sender.failNext = true;
		OtpSendResult failed = service.issue(PHONE, "signup");
		assertFalse(failed.isSent());
		assertEquals("DELIVERY_FAILED", failed.getErrorCode());
		assertEquals(1, store.size());

		timeSource.advance(1L);
		OtpSendResult retried = service.issue(PHONE, "signup");
		assertTrue(retried.isSent());
		assertTrue(service.verify(PHONE, "signup", "333333").isVerified());
	}

	private static final class QueueGenerator implements OtpCodeGenerator {
		private final String[] codes;
		private int index;

		QueueGenerator(String... codes) {
			this.codes = codes;
		}

		@Override
		public String generate() {
			return codes[index++ % codes.length];
		}
	}

	private static final class RecordingSender implements OtpSender {
		final List<String> sentCodes = new ArrayList<String>();
		boolean failNext;

		@Override
		public void send(String phone, String purpose, String code) {
			if (failNext) {
				failNext = false;
				throw new OtpDeliveryException("sms gateway down");
			}
			sentCodes.add(code);
		}
	}
}
