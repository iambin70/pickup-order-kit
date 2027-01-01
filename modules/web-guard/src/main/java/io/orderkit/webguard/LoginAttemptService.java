package io.orderkit.webguard;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 로그인 실패 횟수를 세어 일정 횟수 이상이면 일정 시간 차단한다.
 *
 * 항목 수 상한을 둔 LRU 맵으로 메모리 사용을 제한한다. 단일 인스턴스 기준의 구현이며,
 * 다중 인스턴스 환경에서는 공유 저장소 기반 구현으로 교체해야 한다.
 */
public class LoginAttemptService {

	public static final int DEFAULT_MAX_FAILURES = 5;
	public static final long DEFAULT_BLOCK_MILLIS = 5L * 60L * 1000L;
	public static final int DEFAULT_MAX_ENTRIES = 10000;

	private final int maxFailures;
	private final long blockMillis;
	private final int maxEntries;
	private final TimeSource timeSource;
	private final LinkedHashMap<String, Attempt> attempts;

	public LoginAttemptService() {
		this(DEFAULT_MAX_FAILURES, DEFAULT_BLOCK_MILLIS, DEFAULT_MAX_ENTRIES, TimeSource.SYSTEM);
	}

	public LoginAttemptService(int maxFailures, long blockMillis, int maxEntries, TimeSource timeSource) {
		if (maxFailures < 1) {
			throw new IllegalArgumentException("maxFailures must be positive");
		}
		if (blockMillis <= 0) {
			throw new IllegalArgumentException("blockMillis must be positive");
		}
		if (maxEntries < 1) {
			throw new IllegalArgumentException("maxEntries must be positive");
		}
		if (timeSource == null) {
			throw new IllegalArgumentException("timeSource must not be null");
		}
		this.maxFailures = maxFailures;
		this.blockMillis = blockMillis;
		this.maxEntries = maxEntries;
		this.timeSource = timeSource;
		this.attempts = new LinkedHashMap<String, Attempt>(64, 0.75f, true) {
			private static final long serialVersionUID = 1L;

			@Override
			protected boolean removeEldestEntry(Map.Entry<String, Attempt> eldest) {
				return size() > LoginAttemptService.this.maxEntries;
			}
		};
	}

	public synchronized void loginFailed(String key) {
		String normalized = normalize(key);
		if (normalized == null) {
			return;
		}
		long now = timeSource.currentTimeMillis();
		Attempt attempt = attempts.get(normalized);
		if (attempt == null || (attempt.blockedUntilMillis > 0 && now >= attempt.blockedUntilMillis)) {
			attempt = new Attempt();
			attempts.put(normalized, attempt);
		}
		if (attempt.blockedUntilMillis > now) {
			return;
		}
		attempt.failures++;
		if (attempt.failures >= maxFailures) {
			attempt.blockedUntilMillis = now + blockMillis;
		}
	}

	public synchronized boolean isBlocked(String key) {
		String normalized = normalize(key);
		if (normalized == null) {
			return false;
		}
		Attempt attempt = attempts.get(normalized);
		if (attempt == null || attempt.blockedUntilMillis <= 0) {
			return false;
		}
		if (timeSource.currentTimeMillis() >= attempt.blockedUntilMillis) {
			attempts.remove(normalized);
			return false;
		}
		return true;
	}

	public synchronized long remainingBlockMillis(String key) {
		String normalized = normalize(key);
		if (normalized == null) {
			return 0L;
		}
		Attempt attempt = attempts.get(normalized);
		if (attempt == null || attempt.blockedUntilMillis <= 0) {
			return 0L;
		}
		long remaining = attempt.blockedUntilMillis - timeSource.currentTimeMillis();
		if (remaining <= 0) {
			attempts.remove(normalized);
			return 0L;
		}
		return remaining;
	}

	public synchronized void loginSucceeded(String key) {
		String normalized = normalize(key);
		if (normalized != null) {
			attempts.remove(normalized);
		}
	}

	public synchronized int trackedKeyCount() {
		return attempts.size();
	}

	private static String normalize(String key) {
		if (key == null) {
			return null;
		}
		String trimmed = key.trim();
		return trimmed.length() == 0 ? null : trimmed;
	}

	private static final class Attempt {
		int failures;
		long blockedUntilMillis;
	}
}
