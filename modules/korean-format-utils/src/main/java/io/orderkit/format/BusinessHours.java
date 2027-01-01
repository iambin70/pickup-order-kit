package io.orderkit.format;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BusinessHours {

	private static final Pattern TWELVE_HOUR = Pattern.compile(
			"^\\s*(\\d{1,2}):(\\d{2})(?::\\d{2})?\\s*([AaPp])\\.?[Mm]\\.?\\s*$");
	private static final Pattern TWENTY_FOUR_HOUR = Pattern.compile(
			"^\\s*(\\d{1,2}):(\\d{2})(?::\\d{2})?\\s*$");

	private BusinessHours() {
	}

	/**
	 * 시간 문자열을 HH:mm으로 정규화한다. 해석할 수 없으면 null.
	 */
	public static String normalizeTime(String input) {
		if (input == null) {
			return null;
		}
		String value = input.trim();
		if (value.length() == 0) {
			return null;
		}
		Matcher twelve = TWELVE_HOUR.matcher(value);
		if (twelve.matches()) {
			int hour = Integer.parseInt(twelve.group(1));
			int minute = Integer.parseInt(twelve.group(2));
			if (hour < 1 || hour > 12 || minute < 0 || minute > 59) {
				return null;
			}
			boolean pm = twelve.group(3).equalsIgnoreCase("P");
			if (hour == 12) {
				hour = 0;
			}
			if (pm) {
				hour += 12;
			}
			return TimeRange.formatMinute(hour * 60 + minute);
		}
		Matcher twentyFour = TWENTY_FOUR_HOUR.matcher(value);
		if (twentyFour.matches()) {
			int hour = Integer.parseInt(twentyFour.group(1));
			int minute = Integer.parseInt(twentyFour.group(2));
			if (hour > 23 || minute > 59) {
				return null;
			}
			return TimeRange.formatMinute(hour * 60 + minute);
		}
		return null;
	}

	public static int toMinuteOfDay(String input) {
		String normalized = normalizeTime(input);
		if (normalized == null) {
			return -1;
		}
		return Integer.parseInt(normalized.substring(0, 2)) * 60 + Integer.parseInt(normalized.substring(3));
	}

	/**
	 * 시각 문자열 두 개로 영업시간 범위를 만든다. 잘못된 값이면 IllegalArgumentException.
	 */
	public static TimeRange parseRange(String open, String close) {
		int openMinute = toMinuteOfDay(open);
		int closeMinute = toMinuteOfDay(close);
		if (openMinute < 0) {
			throw new IllegalArgumentException("invalid open time: " + open);
		}
		if (closeMinute < 0) {
			throw new IllegalArgumentException("invalid close time: " + close);
		}
		return new TimeRange(openMinute, closeMinute);
	}

	public static boolean isOpen(String open, String close, int minuteOfDay) {
		return parseRange(open, close).isOpenAt(minuteOfDay);
	}
}
