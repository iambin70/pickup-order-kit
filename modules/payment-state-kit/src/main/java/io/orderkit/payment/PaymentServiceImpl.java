package io.orderkit.payment;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 결제 승인과 환불 처리.
 *
 * 외부 결제 호출은 DB 트랜잭션 밖에서 수행한다.
 * 1) 짧은 트랜잭션에서 READY 거래(또는 REQUESTED 환불 + 환불 가능 금액 예약)를 기록
 * 2) 게이트웨이 호출
 * 3) 짧은 트랜잭션에서 APPROVED/FAILED(또는 COMPLETED/FAILED + 예약 되돌리기)로 확정
 */
@Service
public class PaymentServiceImpl implements PaymentService {

	private static final int MAX_KEY_LENGTH = 128;
	private static final int MAX_REF_LENGTH = 100;
	private static final int MAX_REASON_LENGTH = 255;

	private final PaymentTransactionRepository transactionRepository;
	private final PaymentRefundRepository refundRepository;
	private final PaymentGateway gateway;
	private final TransactionTemplate transactionTemplate;

	@Autowired
	public PaymentServiceImpl(PaymentTransactionRepository transactionRepository,
			PaymentRefundRepository refundRepository, PaymentGateway gateway,
			PlatformTransactionManager transactionManager) {
		this.transactionRepository = transactionRepository;
		this.refundRepository = refundRepository;
		this.gateway = gateway;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
		this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@Override
	public PaymentResult approve(final String idempotencyKey, final String orderRef, final long amount) {
		final String key = requireText(idempotencyKey, "idempotencyKey", MAX_KEY_LENGTH);
		final String order = requireText(orderRef, "orderRef", MAX_REF_LENGTH);
		if (amount <= 0) {
			throw new IllegalArgumentException("amount must be positive");
		}

		ApproveReservation reservation = null;
		for (int attempt = 0; attempt < 2 && reservation == null; attempt++) {
			try {
				reservation = transactionTemplate.execute(new TransactionCallback<ApproveReservation>() {
					@Override
					public ApproveReservation doInTransaction(TransactionStatus status) {
						PaymentTransaction existing = transactionRepository.findByIdempotencyKey(key);
						if (existing != null) {
							if (!existing.getOrderRef().equals(order) || existing.getAmount() != amount) {
								throw new PaymentException("IDEMPOTENCY_CONFLICT",
										"idempotencyKey was already used with different payment parameters");
							}
							if (existing.getStatus() == PaymentStatus.READY) {
								return ApproveReservation.replay(PaymentResult.failure("IN_PROGRESS",
										"payment with this idempotency key is in progress"));
							}
							if (existing.getStatus() == PaymentStatus.FAILED) {
								return ApproveReservation.replay(PaymentResult.failure("PAYMENT_FAILED",
										"previous payment attempt with this idempotency key failed"));
							}
							return ApproveReservation.replay(PaymentResult.success(existing, true));
						}
						PaymentTransaction created = new PaymentTransaction(order, key, gateway.name(), amount,
								System.currentTimeMillis());
						transactionRepository.save(created);
						return ApproveReservation.proceed(created.getId());
					}
				});
			} catch (DataIntegrityViolationException e) {
				// 동시에 같은 키가 삽입된 경우 한 번 더 조회해 기존 결과로 응답한다.
			}
		}
		if (reservation == null) {
			return PaymentResult.failure("IN_PROGRESS", "payment with this idempotency key is in progress");
		}
		if (!reservation.shouldCallGateway) {
			return reservation.replayResult;
		}

		final Long paymentId = reservation.paymentId;
		PaymentGatewayResult gatewayResult;
		try {
			gatewayResult = gateway.approve(new PaymentGatewayRequest(key, order, amount, null));
			if (gatewayResult == null) {
				gatewayResult = PaymentGatewayResult.failure("GATEWAY_ERROR", "empty gateway response");
			}
		} catch (RuntimeException e) {
			gatewayResult = PaymentGatewayResult.failure("GATEWAY_ERROR", e.getMessage());
		}
		final PaymentGatewayResult result = gatewayResult;

		return transactionTemplate.execute(new TransactionCallback<PaymentResult>() {
			@Override
			public PaymentResult doInTransaction(TransactionStatus status) {
				PaymentTransaction tx = transactionRepository.findOne(paymentId);
				long now = System.currentTimeMillis();
				if (result.isSuccess()) {
					tx.markApproved(result.getTransactionId(), now);
					transactionRepository.save(tx);
					return PaymentResult.success(tx, false);
				}
				tx.markFailed(now);
				transactionRepository.save(tx);
				String code = result.getErrorCode() == null ? "PAYMENT_FAILED" : result.getErrorCode();
				return PaymentResult.failure(code, result.getErrorMessage());
			}
		});
	}

	@Override
	public PaymentResult refund(final String idempotencyKey, final String orderRef,
			final long refundAmount, final String reason) {
		final String key = requireText(idempotencyKey, "idempotencyKey", MAX_KEY_LENGTH);
		final String order = requireText(orderRef, "orderRef", MAX_REF_LENGTH);
		if (refundAmount <= 0) {
			throw new IllegalArgumentException("refundAmount must be positive");
		}
		final String safeReason = reason == null ? "" : reason.trim();
		if (safeReason.length() > MAX_REASON_LENGTH) {
			throw new IllegalArgumentException("reason is too long");
		}

		RefundReservation reservation = null;
		for (int attempt = 0; attempt < 4 && reservation == null; attempt++) {
			try {
				reservation = transactionTemplate.execute(new TransactionCallback<RefundReservation>() {
					@Override
					public RefundReservation doInTransaction(TransactionStatus status) {
						return reserveRefund(key, order, refundAmount, safeReason);
					}
				});
			} catch (OptimisticLockingFailureException e) {
				// 다른 환불과 잔액 갱신이 충돌한 경우 다시 읽어 재시도한다.
			} catch (DataIntegrityViolationException e) {
				// 동시에 같은 멱등 키가 삽입된 경우 다시 읽어 기존 기록으로 응답한다.
			}
		}
		if (reservation == null) {
			return PaymentResult.failure("IN_PROGRESS", "refund with this idempotency key is in progress");
		}
		if (!reservation.shouldCallGateway) {
			return reservation.replayResult;
		}

		final Long paymentId = reservation.paymentId;
		final Long refundId = reservation.refundId;
		PaymentGatewayResult gatewayResult;
		try {
			gatewayResult = gateway.cancel(new PaymentGatewayRequest(key, order, refundAmount, safeReason));
			if (gatewayResult == null) {
				gatewayResult = PaymentGatewayResult.failure("GATEWAY_ERROR", "empty gateway response");
			}
		} catch (RuntimeException e) {
			gatewayResult = PaymentGatewayResult.failure("GATEWAY_ERROR", e.getMessage());
		}
		final PaymentGatewayResult result = gatewayResult;

		return transactionTemplate.execute(new TransactionCallback<PaymentResult>() {
			@Override
			public PaymentResult doInTransaction(TransactionStatus status) {
				PaymentTransaction tx = transactionRepository.findOne(paymentId);
				PaymentRefund refund = refundRepository.findOne(refundId);
				long now = System.currentTimeMillis();
				if (result.isSuccess()) {
					refund.markCompleted(result.getTransactionId(), now);
					refundRepository.save(refund);
					return PaymentResult.success(tx, false);
				}
				refund.markFailed(now);
				refundRepository.save(refund);
				tx.revertRefund(refund.getAmount(), now);
				transactionRepository.save(tx);
				String code = result.getErrorCode() == null ? "REFUND_FAILED" : result.getErrorCode();
				return PaymentResult.failure(code, result.getErrorMessage());
			}
		});
	}

	private RefundReservation reserveRefund(final String key, final String order,
			final long refundAmount, final String reason) {
		PaymentRefund existingRefund = refundRepository.findByIdempotencyKey(key);
		if (existingRefund != null) {
			PaymentTransaction existingPayment = transactionRepository.findOne(existingRefund.getPaymentId());
			if (existingPayment == null || !existingPayment.getOrderRef().equals(order)
					|| existingRefund.getAmount() != refundAmount) {
				throw new PaymentException("IDEMPOTENCY_CONFLICT",
						"idempotencyKey was already used with different refund parameters");
			}
			if (existingRefund.getStatus() == RefundStatus.REQUESTED) {
				return RefundReservation.replay(PaymentResult.failure("IN_PROGRESS",
						"refund with this idempotency key is in progress"));
			}
			if (existingRefund.getStatus() == RefundStatus.FAILED) {
				return RefundReservation.replay(PaymentResult.failure("REFUND_FAILED",
						"previous refund attempt with this idempotency key failed"));
			}
			return RefundReservation.replay(PaymentResult.success(existingPayment, true));
		}

		PaymentTransaction payment = findRefundablePayment(order);
		if (payment == null) {
			return RefundReservation.replay(PaymentResult.failure("NO_PAYMENT",
					"no approved payment for order " + order));
		}
		if (payment.getAmount() - payment.getRefundedAmount() < refundAmount) {
			return RefundReservation.replay(PaymentResult.failure("EXCEEDS_REFUNDABLE_AMOUNT",
					"refund amount exceeds refundable amount"));
		}
		long now = System.currentTimeMillis();
		payment.reserveRefund(refundAmount, now);
		transactionRepository.save(payment);
		PaymentRefund refund = refundRepository.save(
				new PaymentRefund(payment.getId(), key, refundAmount, reason, now));
		return RefundReservation.proceed(payment.getId(), refund.getId());
	}

	private PaymentTransaction findRefundablePayment(String orderRef) {
		List<PaymentTransaction> candidates = transactionRepository.findByOrderRefOrderByIdDesc(orderRef);
		for (PaymentTransaction candidate : candidates) {
			PaymentStatus status = candidate.getStatus();
			if (status == PaymentStatus.APPROVED || status == PaymentStatus.PARTIALLY_REFUNDED
					|| status == PaymentStatus.REFUNDED) {
				return candidate;
			}
		}
		return null;
	}

	private static String requireText(String value, String name, int maxLength) {
		if (value == null || value.trim().length() == 0) {
			throw new IllegalArgumentException(name + " must not be empty");
		}
		String trimmed = value.trim();
		if (trimmed.length() > maxLength) {
			throw new IllegalArgumentException(name + " is too long");
		}
		return trimmed;
	}

	private static final class ApproveReservation {
		final boolean shouldCallGateway;
		final Long paymentId;
		final PaymentResult replayResult;

		private ApproveReservation(boolean shouldCallGateway, Long paymentId, PaymentResult replayResult) {
			this.shouldCallGateway = shouldCallGateway;
			this.paymentId = paymentId;
			this.replayResult = replayResult;
		}

		static ApproveReservation proceed(Long paymentId) {
			return new ApproveReservation(true, paymentId, null);
		}

		static ApproveReservation replay(PaymentResult result) {
			return new ApproveReservation(false, null, result);
		}
	}

	private static final class RefundReservation {
		final boolean shouldCallGateway;
		final Long paymentId;
		final Long refundId;
		final PaymentResult replayResult;

		private RefundReservation(boolean shouldCallGateway, Long paymentId, Long refundId,
				PaymentResult replayResult) {
			this.shouldCallGateway = shouldCallGateway;
			this.paymentId = paymentId;
			this.refundId = refundId;
			this.replayResult = replayResult;
		}

		static RefundReservation proceed(Long paymentId, Long refundId) {
			return new RefundReservation(true, paymentId, refundId, null);
		}

		static RefundReservation replay(PaymentResult result) {
			return new RefundReservation(false, null, null, result);
		}
	}
}
