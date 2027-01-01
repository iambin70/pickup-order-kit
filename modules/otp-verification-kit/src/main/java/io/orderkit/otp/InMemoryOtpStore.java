package io.orderkit.otp;

import java.util.HashMap;
import java.util.Map;

/**
 * 단일 인스턴스용 인메모리 저장소.
 */
public class InMemoryOtpStore implements OtpStore {

	private final Map<String, OtpEntry> entries = new HashMap<String, OtpEntry>();

	@Override
	public synchronized OtpEntry find(String phone) {
		return entries.get(phone);
	}

	@Override
	public synchronized void save(OtpEntry entry) {
		entries.put(entry.getPhone(), entry);
	}

	@Override
	public synchronized void remove(String phone) {
		entries.remove(phone);
	}

	public synchronized int size() {
		return entries.size();
	}
}
