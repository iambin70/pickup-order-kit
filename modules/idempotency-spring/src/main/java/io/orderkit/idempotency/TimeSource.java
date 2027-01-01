package io.orderkit.idempotency;

public interface TimeSource {

	long currentTimeMillis();

	TimeSource SYSTEM = new TimeSource() {
		@Override
		public long currentTimeMillis() {
			return System.currentTimeMillis();
		}
	};
}
