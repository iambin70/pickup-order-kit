package io.orderkit.webguard;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 키별 슬라이딩 윈도 로그 기반 요청 제한기.
 *
 * 각 키마다 최근 요청 시각을 보관하며, 윈도 내 요청 수가 한도에 도달하면 거부한다.
 * 단일 인스턴스 기준의 인메모리 구현이다.
 */
public class SlidingWindowRateLimiter {

	public static final int DEFAULT_CLEANUP_THRESHOLD = 10000;

	private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<String, Window>();
	private final TimeSource timeSource;
	private final int cleanupThreshold;

	public SlidingWindowRateLimiter() {
		this(DEFAULT_CLEANUP_THRESHOLD, TimeSource.SYSTEM);
	}

	public SlidingWindowRateLimiter(int cleanupThreshold, TimeSource timeSource) {
		if (cleanupThreshold < 1) {
			throw new IllegalArgumentException("cleanupThreshold must be positive");
		}
		if (timeSource == null) {
			throw new IllegalArgumentException("timeSource must not be null");
		}
		this.cleanupThreshold = cleanupThreshold;
		this.timeSource = timeSource;
	}

	public boolean tryAcquire(String key, int limit, long windowMillis) {
		if (key == null || key.length() == 0 || limit <= 0 || windowMillis <= 0) {
			return false;
		}
		long now = timeSource.currentTimeMillis();
		Window window = windows.get(key);
		if (window == null) {
			Window created = new Window();
			Window existing = windows.putIfAbsent(key, created);
			window = existing != null ? existing : created;
		}
		boolean allowed;
		synchronized (window) {
			window.windowMillis = windowMillis;
			prune(window, now);
			if (window.timestamps.size() < limit) {
				window.timestamps.addLast(now);
				allowed = true;
			} else {
				allowed = false;
			}
		}
		if (windows.size() > cleanupThreshold) {
			cleanup(now);
		}
		return allowed;
	}

	public void clear() {
		windows.clear();
	}

	private void cleanup(long now) {
		Iterator<Map.Entry<String, Window>> iterator = windows.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<String, Window> entry = iterator.next();
			Window window = entry.getValue();
			synchronized (window) {
				prune(window, now);
				if (window.timestamps.isEmpty()) {
					iterator.remove();
				}
			}
		}
	}

	private static void prune(Window window, long now) {
		long cutoff = now - window.windowMillis;
		while (!window.timestamps.isEmpty() && window.timestamps.peekFirst() <= cutoff) {
			window.timestamps.removeFirst();
		}
	}

	private static final class Window {
		final Deque<Long> timestamps = new ArrayDeque<Long>();
		long windowMillis;
	}
}
