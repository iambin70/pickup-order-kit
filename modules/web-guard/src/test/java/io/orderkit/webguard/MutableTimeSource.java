package io.orderkit.webguard;

/**
 * 테스트용 수동 시계.
 */
class MutableTimeSource implements TimeSource {

	private long now;

	MutableTimeSource(long initialMillis) {
		this.now = initialMillis;
	}

	@Override
	public long currentTimeMillis() {
		return now;
	}

	void advance(long millis) {
		this.now += millis;
	}
}
