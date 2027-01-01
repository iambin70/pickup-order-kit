package io.orderkit.payment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;
import java.util.UUID;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = PaymentTestConfig.class)
public class PaymentServiceImplTest {

	@Autowired
	private PaymentService paymentService;

	@Autowired
	private FakePaymentGateway gateway;

	@Autowired
	private PaymentTransactionRepository transactionRepository;

	@Autowired
	private PaymentRefundRepository refundRepository;

	@Before
	public void resetGateway() {
		gateway.reset();
	}

	@Test
	public void approvesAndReplaysSameIdempotencyKey() {
		String order = orderRef();
		String key = key();

		PaymentResult first = paymentService.approve(key, order, 10000L);

		assertTrue(first.isSuccess());
		assertFalse(first.isReplayed());
		assertEquals(PaymentStatus.APPROVED, first.getStatus());
		assertNotNull(first.getProviderTransactionId());
		assertEquals(10000L, first.getAmount());
		assertEquals(0L, first.getRefundedAmount());
		assertEquals(1, gateway.approveCount());

		PaymentResult replay = paymentService.approve(key, order, 10000L);
		assertTrue(replay.isSuccess());
		assertTrue(replay.isReplayed());
		assertEquals(PaymentStatus.APPROVED, replay.getStatus());
		assertEquals(1, gateway.approveCount());

		PaymentTransaction stored = transactionRepository.findByIdempotencyKey(key);
		assertNotNull(stored);
		assertEquals(PaymentStatus.APPROVED, stored.getStatus());
		assertEquals("10000", Long.toString(stored.getAmount()));
		List<PaymentTransaction> forOrder = transactionRepository.findByOrderRefOrderByIdDesc(order);
		assertEquals(1, forOrder.size());
	}

	@Test
	public void rejectsIdempotencyKeyReuseWithDifferentParameters() {
		String order = orderRef();
		String key = key();
		paymentService.approve(key, order, 10000L);

		try {
			paymentService.approve(key, order, 9000L);
			throw new AssertionError("conflict expected");
		} catch (PaymentException e) {
			assertEquals("IDEMPOTENCY_CONFLICT", e.getErrorCode());
		}
		try {
			paymentService.approve(key, orderRef(), 10000L);
			throw new AssertionError("conflict expected");
		} catch (PaymentException e) {
			assertEquals("IDEMPOTENCY_CONFLICT", e.getErrorCode());
		}
		assertEquals(1, gateway.approveCount());
	}

	@Test
	public void marksFailedWhenGatewayRejectsAndAllowsRetryWithNewKey() {
		String order = orderRef();
		String key = key();
		gateway.setFailApprove(true);

		PaymentResult failed = paymentService.approve(key, order, 10000L);
		assertFalse(failed.isSuccess());
		assertEquals("PG_DECLINED", failed.getErrorCode());
		assertEquals(PaymentStatus.FAILED, transactionRepository.findByIdempotencyKey(key).getStatus());
		assertEquals(1, gateway.approveCount());

		PaymentResult replay = paymentService.approve(key, order, 10000L);
		assertFalse(replay.isSuccess());
		assertEquals("PAYMENT_FAILED", replay.getErrorCode());
		assertEquals(1, gateway.approveCount());

		gateway.setFailApprove(false);
		String retryKey = key();
		PaymentResult retried = paymentService.approve(retryKey, order, 10000L);
		assertTrue(retried.isSuccess());
		assertEquals(PaymentStatus.APPROVED, retried.getStatus());
		assertEquals(2, gateway.approveCount());
	}

	@Test
	public void treatsInProgressPaymentAsConflict() {
		String order = orderRef();
		String key = key();
		PaymentTransaction reserved = transactionRepository.save(
				new PaymentTransaction(order, key, gateway.name(), 10000L, System.currentTimeMillis()));
		assertNotNull(reserved.getId());

		PaymentResult result = paymentService.approve(key, order, 10000L);

		assertFalse(result.isSuccess());
		assertEquals("IN_PROGRESS", result.getErrorCode());
		assertEquals(0, gateway.approveCount());
	}

	@Test
	public void refundsPartiallyAndFullyWithReservation() {
		String order = orderRef();
		paymentService.approve(key(), order, 10000L);

		PaymentResult first = paymentService.refund(key(), order, 3000L, "partial");
		assertTrue(first.isSuccess());
		assertEquals(PaymentStatus.PARTIALLY_REFUNDED, first.getStatus());
		assertEquals(3000L, first.getRefundedAmount());
		assertEquals(3000L, gateway.getCancelRequests().get(0).getAmount());
		assertEquals("partial", gateway.getCancelRequests().get(0).getReason());

		PaymentResult second = paymentService.refund(key(), order, 7000L, "remaining");
		assertTrue(second.isSuccess());
		assertEquals(PaymentStatus.REFUNDED, second.getStatus());
		assertEquals(10000L, second.getRefundedAmount());
		assertEquals(2, gateway.cancelCount());

		PaymentTransaction tx = transactionRepository.findByOrderRefOrderByIdDesc(order).get(0);
		assertEquals(10000L, tx.getRefundedAmount());
		assertEquals(PaymentStatus.REFUNDED, tx.getStatus());
	}

	@Test
	public void rejectsRefundExceedingRefundableAmount() {
		String order = orderRef();
		paymentService.approve(key(), order, 10000L);
		paymentService.refund(key(), order, 3000L, "first");

		PaymentResult result = paymentService.refund(key(), order, 8000L, "too much");

		assertFalse(result.isSuccess());
		assertEquals("EXCEEDS_REFUNDABLE_AMOUNT", result.getErrorCode());
		assertEquals(1, gateway.cancelCount());
		PaymentTransaction tx = transactionRepository.findByOrderRefOrderByIdDesc(order).get(0);
		assertEquals(3000L, tx.getRefundedAmount());
		assertEquals(PaymentStatus.PARTIALLY_REFUNDED, tx.getStatus());
	}

	@Test
	public void replaysCompletedRefundWithoutCallingGatewayAgain() {
		String order = orderRef();
		paymentService.approve(key(), order, 10000L);
		String refundKey = key();
		paymentService.refund(refundKey, order, 3000L, "partial");

		PaymentResult replay = paymentService.refund(refundKey, order, 3000L, "partial");

		assertTrue(replay.isSuccess());
		assertTrue(replay.isReplayed());
		assertEquals(3000L, replay.getRefundedAmount());
		assertEquals(1, gateway.cancelCount());
		PaymentTransaction tx = transactionRepository.findByOrderRefOrderByIdDesc(order).get(0);
		assertEquals(3000L, tx.getRefundedAmount());

		try {
			paymentService.refund(refundKey, order, 4000L, "different");
			throw new AssertionError("conflict expected");
		} catch (PaymentException e) {
			assertEquals("IDEMPOTENCY_CONFLICT", e.getErrorCode());
		}
	}

	@Test
	public void revertsReservationWhenGatewayCancelFails() {
		String order = orderRef();
		paymentService.approve(key(), order, 10000L);
		gateway.setFailCancel(true);
		String refundKey = key();

		PaymentResult failed = paymentService.refund(refundKey, order, 3000L, "partial");
		assertFalse(failed.isSuccess());
		assertEquals("PG_CANCEL_FAILED", failed.getErrorCode());

		PaymentTransaction afterFailure = transactionRepository.findByOrderRefOrderByIdDesc(order).get(0);
		assertEquals(0L, afterFailure.getRefundedAmount());
		assertEquals(PaymentStatus.APPROVED, afterFailure.getStatus());
		PaymentRefund refund = refundRepository.findByIdempotencyKey(refundKey);
		assertEquals(RefundStatus.FAILED, refund.getStatus());

		PaymentResult replay = paymentService.refund(refundKey, order, 3000L, "partial");
		assertFalse(replay.isSuccess());
		assertEquals("REFUND_FAILED", replay.getErrorCode());
		assertEquals(1, gateway.cancelCount());

		gateway.setFailCancel(false);
		PaymentResult retried = paymentService.refund(key(), order, 3000L, "partial");
		assertTrue(retried.isSuccess());
		assertEquals(3000L, retried.getRefundedAmount());
		assertEquals(2, gateway.cancelCount());
	}

	private static String orderRef() {
		return "order-" + UUID.randomUUID().toString();
	}

	private static String key() {
		return "pay-" + UUID.randomUUID().toString();
	}
}
