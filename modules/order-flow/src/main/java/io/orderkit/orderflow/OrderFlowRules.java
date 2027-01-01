package io.orderkit.orderflow;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * 주문 상태 전이 규칙과 행위자 권한.
 *
 * REQUESTED --ACCEPT(STORE/ADMIN)--> ACCEPTED --PICK_UP(STORE/ADMIN)--> PICKED_UP
 * REQUESTED --REJECT(STORE/ADMIN)--> REJECTED
 * REQUESTED/ACCEPTED --CANCEL--> CANCELED
 */
public final class OrderFlowRules {

	private OrderFlowRules() {
	}

	public static OrderStatus apply(OrderStatus current, OrderCommand command, OrderActor actor) {
		if (current == null || command == null || actor == null) {
			throw new IllegalArgumentException("current, command and actor must not be null");
		}
		if (!isActorAllowed(command, actor)) {
			throw new OrderAccessDeniedException(actor + " cannot execute " + command);
		}
		OrderStatus next = target(current, command);
		if (next == null) {
			throw new OrderTransitionException("cannot apply " + command + " to " + current);
		}
		return next;
	}

	public static boolean isActorAllowed(OrderCommand command, OrderActor actor) {
		if (command == OrderCommand.CANCEL) {
			return true;
		}
		return actor == OrderActor.STORE || actor == OrderActor.ADMIN;
	}

	public static OrderStatus target(OrderStatus current, OrderCommand command) {
		switch (command) {
		case ACCEPT:
			return current == OrderStatus.REQUESTED ? OrderStatus.ACCEPTED : null;
		case REJECT:
			return current == OrderStatus.REQUESTED ? OrderStatus.REJECTED : null;
		case PICK_UP:
			return current == OrderStatus.ACCEPTED ? OrderStatus.PICKED_UP : null;
		case CANCEL:
			return (current == OrderStatus.REQUESTED || current == OrderStatus.ACCEPTED)
					? OrderStatus.CANCELED : null;
		default:
			return null;
		}
	}

	public static Set<OrderStatus> nextStatuses(OrderStatus current) {
		if (current == null) {
			return Collections.emptySet();
		}
		EnumSet<OrderStatus> next = EnumSet.noneOf(OrderStatus.class);
		for (OrderCommand command : OrderCommand.values()) {
			OrderStatus target = target(current, command);
			if (target != null) {
				next.add(target);
			}
		}
		return Collections.unmodifiableSet(next);
	}
}
