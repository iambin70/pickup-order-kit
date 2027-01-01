package io.orderkit.idempotency;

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
