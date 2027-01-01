package io.orderkit.orderflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.context.ApplicationListener;

public class OrderEventListener implements ApplicationListener<OrderStatusChangedEvent> {

	private final List<OrderStatusChangedEvent> events = new ArrayList<OrderStatusChangedEvent>();

	@Override
	public synchronized void onApplicationEvent(OrderStatusChangedEvent event) {
		events.add(event);
	}

	public synchronized List<OrderStatusChangedEvent> getEvents() {
		return Collections.unmodifiableList(new ArrayList<OrderStatusChangedEvent>(events));
	}

	public synchronized void clear() {
		events.clear();
	}
}
