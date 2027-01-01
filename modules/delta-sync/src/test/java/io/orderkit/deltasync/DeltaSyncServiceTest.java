package io.orderkit.deltasync;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.junit.Test;

public class DeltaSyncServiceTest {

	private final DeltaSyncService service = new DeltaSyncService();

	@Test
	public void pagesThroughItemsWithSameUtime() {
		List<SimpleItem> items = new ArrayList<SimpleItem>();
		items.add(new SimpleItem(1L, 100L, false));
		items.add(new SimpleItem(2L, 100L, false));
		items.add(new SimpleItem(3L, 200L, false));
		items.add(new SimpleItem(4L, 200L, false));
		items.add(new SimpleItem(5L, 300L, true));
		FakeSource source = new FakeSource(items);

		SyncPage<SimpleItem> first = service.fetch(source, null, 2);
		assertEquals(2, first.getItems().size());
		assertEquals(Long.valueOf(1L), first.getItems().get(0).getId());
		assertEquals(Long.valueOf(2L), first.getItems().get(1).getId());
		assertTrue(first.isHasMore());
		assertEquals("100:2", first.getNextCursor());

		SyncPage<SimpleItem> second = service.fetch(source, first.getNextCursor(), 2);
		assertEquals(2, second.getItems().size());
		assertEquals(Long.valueOf(3L), second.getItems().get(0).getId());
		assertEquals(Long.valueOf(4L), second.getItems().get(1).getId());
		assertTrue(second.isHasMore());
		assertEquals("200:4", second.getNextCursor());

		SyncPage<SimpleItem> third = service.fetch(source, second.getNextCursor(), 2);
		assertEquals(1, third.getItems().size());
		assertEquals(Long.valueOf(5L), third.getItems().get(0).getId());
		assertTrue(third.getItems().get(0).isDeleted());
		assertFalse(third.isHasMore());
		assertEquals("300:5", third.getNextCursor());

		SyncPage<SimpleItem> fourth = service.fetch(source, third.getNextCursor(), 2);
		assertTrue(fourth.getItems().isEmpty());
		assertFalse(fourth.isHasMore());
		assertEquals("300:5", fourth.getNextCursor());
	}

	@Test
	public void asksSourceForLimitPlusOneAndNormalizesLimit() {
		FakeSource source = new FakeSource(Collections.<SimpleItem>emptyList());

		service.fetch(source, null, 0);
		assertEquals(DeltaSyncService.DEFAULT_LIMIT + 1, source.lastRequestedLimit);

		service.fetch(source, null, -5);
		assertEquals(DeltaSyncService.DEFAULT_LIMIT + 1, source.lastRequestedLimit);

		service.fetch(source, null, 9999);
		assertEquals(DeltaSyncService.MAX_LIMIT + 1, source.lastRequestedLimit);

		service.fetch(source, null, 10);
		assertEquals(11, source.lastRequestedLimit);
	}

	static final class SimpleItem implements Syncable {
		private final Long id;
		private final long utime;
		private final boolean deleted;

		SimpleItem(Long id, long utime, boolean deleted) {
			this.id = id;
			this.utime = utime;
			this.deleted = deleted;
		}

		@Override
		public Long getId() {
			return id;
		}

		@Override
		public long getUtime() {
			return utime;
		}

		@Override
		public boolean isDeleted() {
			return deleted;
		}
	}

	static final class FakeSource implements SyncSource<SimpleItem> {
		private final List<SimpleItem> items;
		int lastRequestedLimit;

		FakeSource(List<SimpleItem> items) {
			List<SimpleItem> copy = new ArrayList<SimpleItem>(items);
			Collections.sort(copy, new Comparator<SimpleItem>() {
				@Override
				public int compare(SimpleItem a, SimpleItem b) {
					if (a.getUtime() != b.getUtime()) {
						return a.getUtime() < b.getUtime() ? -1 : 1;
					}
					return a.getId().compareTo(b.getId());
				}
			});
			this.items = copy;
		}

		@Override
		public List<SimpleItem> findChanged(SyncCursor after, int limitPlusOne) {
			lastRequestedLimit = limitPlusOne;
			List<SimpleItem> result = new ArrayList<SimpleItem>();
			for (SimpleItem item : items) {
				boolean afterCursor = item.getUtime() > after.getUtime()
						|| (item.getUtime() == after.getUtime() && item.getId().longValue() > after.getId());
				if (afterCursor) {
					result.add(item);
					if (result.size() >= limitPlusOne) {
						break;
					}
				}
			}
			return result;
		}
	}
}
