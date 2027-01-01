package io.orderkit.deltasync;

/**
 * 동기화 커서. (utime, id) 복합 정렬 기준을 불투명한 문자열 "utime:id"로 표현한다.
 * 같은 utime을 가진 행이 여러 개여도 id로 순서가 유일해 누락·중복이 없다.
 */
public final class SyncCursor {

	public static final SyncCursor FIRST = new SyncCursor(0L, 0L);

	private final long utime;
	private final long id;

	public SyncCursor(long utime, long id) {
		if (utime < 0 || id < 0) {
			throw new IllegalArgumentException("cursor values must not be negative");
		}
		this.utime = utime;
		this.id = id;
	}

	public static SyncCursor of(long utime, long id) {
		return new SyncCursor(utime, id);
	}

	/**
	 * null/빈 문자열은 첫 커서로 본다. 형식이 잘못되면 IllegalArgumentException.
	 */
	public static SyncCursor parse(String text) {
		if (text == null || text.trim().length() == 0) {
			return FIRST;
		}
		String trimmed = text.trim();
		int colon = trimmed.indexOf(':');
		if (colon <= 0 || colon == trimmed.length() - 1 || colon != trimmed.lastIndexOf(':')) {
			throw new IllegalArgumentException("invalid cursor: " + text);
		}
		try {
			long utime = Long.parseLong(trimmed.substring(0, colon));
			long id = Long.parseLong(trimmed.substring(colon + 1));
			return new SyncCursor(utime, id);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("invalid cursor: " + text);
		}
	}

	public long getUtime() {
		return utime;
	}

	public long getId() {
		return id;
	}

	public String asString() {
		return utime + ":" + id;
	}

	@Override
	public String toString() {
		return asString();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof SyncCursor)) {
			return false;
		}
		SyncCursor other = (SyncCursor) o;
		return utime == other.utime && id == other.id;
	}

	@Override
	public int hashCode() {
		int result = (int) (utime ^ (utime >>> 32));
		result = 31 * result + (int) (id ^ (id >>> 32));
		return result;
	}
}
