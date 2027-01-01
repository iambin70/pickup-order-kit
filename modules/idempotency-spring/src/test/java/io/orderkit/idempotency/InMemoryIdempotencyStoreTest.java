package io.orderkit.idempotency;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class InMemoryIdempotencyStoreTest {

	@Test
	public void insertsOnlyOnce() {
		InMemoryIdempotencyStore store = new InMemoryIdempotencyStore();

		assertTrue(store.tryInsert("key-0001", "fp-1", 1000L, 2000L));
		assertFalse(store.tryInsert("key-0001", "fp-1", 1100L, 2100L));

		IdempotencyRecord record = store.find("key-0001", 1500L);
		assertNotNull(record);
		assertEquals(IdempotencyStatus.IN_PROGRESS, record.getStatus());
	}

	@Test
	public void releaseRemovesOnlyInProgress() {
		InMemoryIdempotencyStore store = new InMemoryIdempotencyStore();
		store.tryInsert("key-0001", "fp-1", 1000L, 2000L);
		store.release("key-0001");
		assertNull(store.find("key-0001", 1500L));

		store.tryInsert("key-0002", "fp-2", 1000L, 2000L);
		store.complete("key-0002", 200, "text/plain", "done", 1200L, 5000L);
		store.release("key-0002");
		assertNotNull(store.find("key-0002", 1500L));
	}

	@Test
	public void expiredRecordIsRemovedOnFind() {
		InMemoryIdempotencyStore store = new InMemoryIdempotencyStore();
		store.tryInsert("key-0001", "fp-1", 1000L, 2000L);

		assertNull(store.find("key-0001", 2000L));
		assertTrue(store.tryInsert("key-0001", "fp-1", 2000L, 3000L));
	}

}
