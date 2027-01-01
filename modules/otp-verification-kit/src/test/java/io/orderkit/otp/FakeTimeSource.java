package io.orderkit.otp;

import io.orderkit.webguard.TimeSource;

class FakeTimeSource implements TimeSource {

	private long now;

	FakeTimeSource(long initialMillis) {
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
