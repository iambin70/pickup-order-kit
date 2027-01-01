package io.orderkit.payment;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

	PaymentTransaction findByIdempotencyKey(String idempotencyKey);

	List<PaymentTransaction> findByOrderRefOrderByIdDesc(String orderRef);
}
