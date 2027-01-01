package io.orderkit.deltasync;

import java.util.ArrayList;
import java.util.List;

/**
 * 커서 기반 증분 동기화 페이지 조립.
 *
 * 소스에는 limit보다 하나 더 요청해 다음 페이지 존재 여부를 판단하고,
 * 응답의 nextCursor는 마지막으로 돌려준 항목의 (utime, id)를 가리킨다.
 */
public class DeltaSyncService {

	public static final int DEFAULT_LIMIT = 100;
	public static final int MAX_LIMIT = 500;

	public <T extends Syncable> SyncPage<T> fetch(SyncSource<T> source, String cursorText, int requestedLimit) {
		if (source == null) {
			throw new IllegalArgumentException("source must not be null");
		}
		SyncCursor cursor = SyncCursor.parse(cursorText);
		int limit = normalizeLimit(requestedLimit);
		List<T> fetched = source.findChanged(cursor, limit + 1);
		if (fetched == null) {
			fetched = new ArrayList<T>();
		}
		boolean hasMore = fetched.size() > limit;
		List<T> items = new ArrayList<T>(hasMore ? fetched.subList(0, limit) : fetched);
		String nextCursor;
		if (items.isEmpty()) {
			nextCursor = cursor.asString();
		} else {
			T last = items.get(items.size() - 1);
			if (last.getId() == null) {
				throw new IllegalStateException("sync item has null id");
			}
			nextCursor = SyncCursor.of(last.getUtime(), last.getId().longValue()).asString();
		}
		return new SyncPage<T>(items, nextCursor, hasMore, System.currentTimeMillis());
	}

	public static int normalizeLimit(int requestedLimit) {
		if (requestedLimit <= 0) {
			return DEFAULT_LIMIT;
		}
		return Math.min(requestedLimit, MAX_LIMIT);
	}
}
