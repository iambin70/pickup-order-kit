package io.orderkit.webguard;

/**
 * 현재 시각을 제공하는 추상화. 테스트에서 시간을 결정적으로 제어하기 위해 사용한다.
 */
public interface TimeSource {

	long currentTimeMillis();

	TimeSource SYSTEM = new TimeSource() {
		@Override
		public long currentTimeMillis() {
			return System.currentTimeMillis();
		}
	};
}
