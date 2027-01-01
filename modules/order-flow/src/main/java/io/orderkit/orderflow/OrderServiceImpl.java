package io.orderkit.orderflow;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderServiceImpl implements OrderService {

	private static final int MAX_KEY_LENGTH = 128;

	private final OrderRepository orderRepository;
	private final OrderCommandLogRepository commandLogRepository;
	private final ApplicationEventPublisher eventPublisher;

	@Autowired
	public OrderServiceImpl(OrderRepository orderRepository, OrderCommandLogRepository commandLogRepository,
			ApplicationEventPublisher eventPublisher) {
		this.orderRepository = orderRepository;
		this.commandLogRepository = commandLogRepository;
		this.eventPublisher = eventPublisher;
	}

	@Override
	@Transactional
	public OrderFlowResult placeOrder(String customerRef, String storeRef, long amount) {
		if (customerRef == null || customerRef.trim().length() == 0) {
			throw new IllegalArgumentException("customerRef must not be empty");
		}
		if (storeRef == null || storeRef.trim().length() == 0) {
			throw new IllegalArgumentException("storeRef must not be empty");
		}
		if (amount <= 0) {
			throw new IllegalArgumentException("amount must be positive");
		}
		OrderEntity order = new OrderEntity(customerRef.trim(), storeRef.trim(), amount, System.currentTimeMillis());
		orderRepository.save(order);
		return new OrderFlowResult(order.getId(), order.getStatus(), false);
	}

	@Override
	@Transactional
	public OrderFlowResult applyCommand(Long orderId, String idempotencyKey, OrderCommand command,
			OrderActor actor) {
		if (orderId == null) {
			throw new IllegalArgumentException("orderId must not be null");
		}
		if (idempotencyKey == null || idempotencyKey.trim().length() == 0) {
			throw new IllegalArgumentException("idempotencyKey must not be empty");
		}
		String key = idempotencyKey.trim();
		if (key.length() > MAX_KEY_LENGTH) {
			throw new IllegalArgumentException("idempotencyKey is too long");
		}
		if (command == null || actor == null) {
			throw new IllegalArgumentException("command and actor must not be null");
		}

		OrderCommandLog existingLog = commandLogRepository.findByIdempotencyKey(key);
		if (existingLog != null) {
			if (!existingLog.getOrderId().equals(orderId)
					|| existingLog.getCommand() != command
					|| existingLog.getActor() != actor) {
				throw new OrderIdempotencyConflictException("idempotency key was used for a different command");
			}
			return new OrderFlowResult(existingLog.getOrderId(), existingLog.getResultStatus(), true);
		}

		OrderEntity order = orderRepository.findOne(orderId);
		if (order == null) {
			throw new OrderNotFoundException("order not found: " + orderId);
		}
		OrderStatus from = order.getStatus();
		OrderStatus to = OrderFlowRules.apply(from, command, actor);
		long now = System.currentTimeMillis();
		order.changeStatus(to, now);
		orderRepository.save(order);
		commandLogRepository.save(new OrderCommandLog(key, orderId, command, actor, to, now));
		eventPublisher.publishEvent(new OrderStatusChangedEvent(orderId, from, to, command, actor, now));
		return new OrderFlowResult(orderId, to, false);
	}

	@Override
	@Transactional(readOnly = true)
	public OrderEntity getOrder(Long orderId) {
		OrderEntity order = orderRepository.findOne(orderId);
		if (order == null) {
			throw new OrderNotFoundException("order not found: " + orderId);
		}
		return order;
	}

	@Override
	@Transactional(readOnly = true)
	public List<OrderEntity> listOrders() {
		return orderRepository.findAll();
	}

	@Override
	@Transactional(readOnly = true)
	public long countCommandLogs() {
		return commandLogRepository.count();
	}
}
