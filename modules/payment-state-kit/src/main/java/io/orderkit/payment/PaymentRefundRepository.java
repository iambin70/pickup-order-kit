package io.orderkit.payment;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRefundRepository extends JpaRepository<PaymentRefund, Long> {

	PaymentRefund findByIdempotencyKey(String idempotencyKey);

	List<PaymentRefund> findByPaymentIdOrderByIdAsc(Long paymentId);
}
