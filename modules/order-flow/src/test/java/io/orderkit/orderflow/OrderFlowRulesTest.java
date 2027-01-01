package io.orderkit.orderflow;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OrderFlowRulesTest {

	@Test
	public void allowsPickUpOnlyAfterAcceptance() {
		assertEquals(OrderStatus.PICKED_UP, OrderFlowRules.apply(OrderStatus.ACCEPTED, OrderCommand.PICK_UP, OrderActor.STORE));
		assertTransitionFails(OrderStatus.REQUESTED, OrderCommand.PICK_UP, OrderActor.STORE);
		assertTransitionFails(OrderStatus.REJECTED, OrderCommand.PICK_UP, OrderActor.STORE);
		assertTransitionFails(OrderStatus.CANCELED, OrderCommand.PICK_UP, OrderActor.STORE);
	}

	@Test
	public void deniesCustomerStoreCommands() {
		assertAccessDenied(OrderStatus.REQUESTED, OrderCommand.ACCEPT, OrderActor.CUSTOMER);
		assertAccessDenied(OrderStatus.ACCEPTED, OrderCommand.PICK_UP, OrderActor.CUSTOMER);
	}

	private static void assertTransitionFails(OrderStatus current, OrderCommand command, OrderActor actor) {
		try {
			OrderFlowRules.apply(current, command, actor);
		} catch (OrderTransitionException e) {
			return;
		}
		throw new AssertionError(command + " should not be allowed from " + current);
	}

	private static void assertAccessDenied(OrderStatus current, OrderCommand command, OrderActor actor) {
		try {
			OrderFlowRules.apply(current, command, actor);
		} catch (OrderAccessDeniedException e) {
			return;
		}
		throw new AssertionError(actor + " should not be allowed to " + command);
	}
}
