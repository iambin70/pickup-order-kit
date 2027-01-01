package io.orderkit.orderflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = OrderFlowTestConfig.class)
@Transactional
public class OrderServiceIntegrationTest {

	@Autowired
	private OrderService orderService;

	@Autowired
	private OrderEventListener listener;

	@Before
	public void clearEvents() {
		listener.clear();
	}

	@Test
	public void storeAcceptsThenPicksUpAndPublishesEvents() {
		Long orderId = orderService.placeOrder("customer-1", "store-1", 12000).getOrderId();

		OrderFlowResult accepted = orderService.applyCommand(orderId, key(), OrderCommand.ACCEPT, OrderActor.STORE);
		assertEquals(OrderStatus.ACCEPTED, accepted.getStatus());
		assertFalse(accepted.isReplayed());

		OrderFlowResult pickedUp = orderService.applyCommand(orderId, key(), OrderCommand.PICK_UP, OrderActor.STORE);
		assertEquals(OrderStatus.PICKED_UP, pickedUp.getStatus());
		assertEquals(OrderStatus.PICKED_UP, orderService.getOrder(orderId).getStatus());

		assertEquals(2, listener.getEvents().size());
		OrderStatusChangedEvent first = listener.getEvents().get(0);
		assertEquals(OrderStatus.REQUESTED, first.getFromStatus());
		assertEquals(OrderStatus.ACCEPTED, first.getToStatus());
		assertEquals(OrderActor.STORE, first.getActor());
		assertEquals(OrderStatus.PICKED_UP, listener.getEvents().get(1).getToStatus());
	}

	@Test
	public void replaysSameCommandWithSameIdempotencyKey() {
		Long orderId = orderService.placeOrder("customer-1", "store-1", 12000).getOrderId();
		String key = key();

		OrderFlowResult first = orderService.applyCommand(orderId, key, OrderCommand.ACCEPT, OrderActor.STORE);
		OrderFlowResult second = orderService.applyCommand(orderId, key, OrderCommand.ACCEPT, OrderActor.STORE);

		assertFalse(first.isReplayed());
		assertTrue(second.isReplayed());
		assertEquals(OrderStatus.ACCEPTED, second.getStatus());
		assertEquals(1, listener.getEvents().size());
		assertEquals(1, orderService.countCommandLogs());
	}

	@Test(expected = OrderIdempotencyConflictException.class)
	public void rejectsKeyReuseForDifferentCommand() {
		Long orderId = orderService.placeOrder("customer-1", "store-1", 12000).getOrderId();
		String key = key();
		orderService.applyCommand(orderId, key, OrderCommand.ACCEPT, OrderActor.STORE);
		orderService.applyCommand(orderId, key, OrderCommand.REJECT, OrderActor.STORE);
	}

	private static String key() {
		return "cmd-" + java.util.UUID.randomUUID().toString();
	}
}
