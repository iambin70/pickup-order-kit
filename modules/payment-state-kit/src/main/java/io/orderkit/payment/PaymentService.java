package io.orderkit.payment;

/**
 * 결제 승인/환불 서비스.
 */
public interface PaymentService {

	PaymentResult approve(String idempotencyKey, String orderRef, long amount);

	PaymentResult refund(String idempotencyKey, String orderRef, long refundAmount, String reason);
}
