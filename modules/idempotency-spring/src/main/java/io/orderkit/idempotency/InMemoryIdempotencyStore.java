package io.orderkit.idempotency;

import java.util.LinkedHashMap;
import java.util.Map;

public class InMemoryIdempotencyStore implements IdempotencyStore {

	public static final int DEFAULT_MAX_ENTRIES = 10000;

	private final int maxEntries;
	private final LinkedHashMap<String, IdempotencyRecord> records;

	public InMemoryIdempotencyStore() {
		this(DEFAULT_MAX_ENTRIES);
	}

	public InMemoryIdempotencyStore(int maxEntries) {
		if (maxEntries < 1) {
			throw new IllegalArgumentException("maxEntries must be positive");
		}
		this.maxEntries = maxEntries;
		this.records = new LinkedHashMap<String, IdempotencyRecord>(64, 0.75f, true) {
			private static final long serialVersionUID = 1L;

			@Override
			protected boolean removeEldestEntry(Map.Entry<String, IdempotencyRecord> eldest) {
				return size() > InMemoryIdempotencyStore.this.maxEntries;
			}
		};
	}

	@Override
	public synchronized IdempotencyRecord find(String key, long nowMillis) {
		IdempotencyRecord record = records.get(key);
		if (record == null) {
			return null;
		}
		if (record.getExpiresAtMillis() <= nowMillis) {
			records.remove(key);
			return null;
		}
		return record;
	}

	@Override
	public synchronized boolean tryInsert(String key, String fingerprint, long nowMillis, long expiresAtMillis) {
		if (records.containsKey(key)) {
			return false;
		}
		records.put(key, new IdempotencyRecord(key, fingerprint, IdempotencyStatus.IN_PROGRESS,
				-1, null, null, nowMillis, 0L, expiresAtMillis));
		return true;
	}

	@Override
	public synchronized void complete(String key, int responseStatus, String contentType, String responseBody,
			long completedAtMillis, long expiresAtMillis) {
		IdempotencyRecord existing = records.get(key);
		if (existing == null || existing.getStatus() != IdempotencyStatus.IN_PROGRESS) {
			return;
		}
		records.put(key, new IdempotencyRecord(key, existing.getFingerprint(), IdempotencyStatus.COMPLETED,
				responseStatus, contentType, responseBody, existing.getCreatedAtMillis(),
				completedAtMillis, expiresAtMillis));
	}

	@Override
	public synchronized void release(String key) {
		IdempotencyRecord existing = records.get(key);
		if (existing != null && existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
			records.remove(key);
		}
	}
}
