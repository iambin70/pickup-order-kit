package io.orderkit.deltasync;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SyncPage<T> {

	private final List<T> items;
	private final String nextCursor;
	private final boolean hasMore;
	private final long serverTimeMillis;

	public SyncPage(List<T> items, String nextCursor, boolean hasMore, long serverTimeMillis) {
		this.items = Collections.unmodifiableList(new ArrayList<T>(items));
		this.nextCursor = nextCursor;
		this.hasMore = hasMore;
		this.serverTimeMillis = serverTimeMillis;
	}

	public List<T> getItems() {
		return items;
	}

	public String getNextCursor() {
		return nextCursor;
	}

	public boolean isHasMore() {
		return hasMore;
	}

	public long getServerTimeMillis() {
		return serverTimeMillis;
	}
}
