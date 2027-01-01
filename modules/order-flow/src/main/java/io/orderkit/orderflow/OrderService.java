package io.orderkit.orderflow;

import java.util.List;

public interface OrderService {

	OrderFlowResult placeOrder(String customerRef, String storeRef, long amount);

	OrderFlowResult applyCommand(Long orderId, String idempotencyKey, OrderCommand command, OrderActor actor);

	OrderEntity getOrder(Long orderId);

	List<OrderEntity> listOrders();

	long countCommandLogs();
}
