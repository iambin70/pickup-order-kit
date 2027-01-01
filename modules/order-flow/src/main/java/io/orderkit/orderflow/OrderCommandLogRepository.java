package io.orderkit.orderflow;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderCommandLogRepository extends JpaRepository<OrderCommandLog, Long> {

	OrderCommandLog findByIdempotencyKey(String idempotencyKey);
}
