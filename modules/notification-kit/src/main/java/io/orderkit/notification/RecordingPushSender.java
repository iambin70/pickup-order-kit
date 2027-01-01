package io.orderkit.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RecordingPushSender implements PushSender {

	private final String name;
	private final List<PushMessage> sent = new ArrayList<PushMessage>();
	private int counter;

	public RecordingPushSender() {
		this("recording");
	}

	public RecordingPushSender(String name) {
		this.name = name;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public synchronized PushResult send(PushMessage message) {
		if (message == null) {
			throw new IllegalArgumentException("message must not be null");
		}
		sent.add(message);
		counter++;
		return PushResult.success("recorded-" + counter);
	}

	public synchronized List<PushMessage> getSentMessages() {
		return Collections.unmodifiableList(new ArrayList<PushMessage>(sent));
	}

	public synchronized void clear() {
		sent.clear();
	}
}
