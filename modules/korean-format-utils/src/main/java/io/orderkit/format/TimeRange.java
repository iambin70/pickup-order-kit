package io.orderkit.format;

/**
 * 하루 영업시간 범위. 분 단위(0~1439)로 표현하며 자정을 넘기는 범위도 지원한다.
 * 예: 18:00 ~ 02:00
 */
public final class TimeRange {

	private final int openMinute;
	private final int closeMinute;

	public TimeRange(int openMinute, int closeMinute) {
		if (openMinute < 0 || openMinute >= 1440) {
			throw new IllegalArgumentException("openMinute out of range");
		}
		if (closeMinute < 0 || closeMinute >= 1440) {
			throw new IllegalArgumentException("closeMinute out of range");
		}
		if (openMinute == closeMinute) {
			throw new IllegalArgumentException("open and close must differ");
		}
		this.openMinute = openMinute;
		this.closeMinute = closeMinute;
	}

	public int getOpenMinute() {
		return openMinute;
	}

	public int getCloseMinute() {
		return closeMinute;
	}

	public boolean isOvernight() {
		return closeMinute < openMinute;
	}

	public boolean isOpenAt(int minuteOfDay) {
		if (minuteOfDay < 0 || minuteOfDay >= 1440) {
			return false;
		}
		if (isOvernight()) {
			return minuteOfDay >= openMinute || minuteOfDay < closeMinute;
		}
		return minuteOfDay >= openMinute && minuteOfDay < closeMinute;
	}

	public String getOpenText() {
		return formatMinute(openMinute);
	}

	public String getCloseText() {
		return formatMinute(closeMinute);
	}

	public static String formatMinute(int minuteOfDay) {
		int hour = minuteOfDay / 60;
		int minute = minuteOfDay % 60;
		return (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
	}
}
