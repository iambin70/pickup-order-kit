package io.orderkit.notification;

public interface PushSender {

	String name();

	PushResult send(PushMessage message);
}
