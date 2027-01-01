package io.orderkit.format;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class PhoneNumbers {

	private static final Set<String> AREA_CODES = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"02", "031", "032", "033", "041", "042", "043", "044",
			"051", "052", "053", "054", "055", "061", "062", "063", "064", "070")));

	private PhoneNumbers() {
	}

	/**
	 * 숫자만 남기고 국가번호(+82, 0082)를 국내 형식으로 바꾼다. 숫자가 없으면 null.
	 */
	public static String normalize(String input) {
		if (input == null) {
			return null;
		}
		String trimmed = input.trim();
		if (trimmed.length() == 0) {
			return null;
		}
		StringBuilder digits = new StringBuilder(trimmed.length());
		for (int i = 0; i < trimmed.length(); i++) {
			char c = trimmed.charAt(i);
			if (c >= '0' && c <= '9') {
				digits.append(c);
			}
		}
		if (digits.length() == 0) {
			return null;
		}
		String value = digits.toString();
		if (trimmed.startsWith("+82")) {
			String rest = value.substring(2);
			return rest.startsWith("0") ? rest : "0" + rest;
		}
		if (value.startsWith("0082")) {
			String rest = value.substring(4);
			return rest.startsWith("0") ? rest : "0" + rest;
		}
		return value;
	}

	public static boolean isValidMobile(String input) {
		String normalized = normalize(input);
		if (normalized == null) {
			return false;
		}
		if (normalized.startsWith("010")) {
			return normalized.length() == 11;
		}
		return normalized.matches("^01[16789]\\d{7,8}$");
	}

	public static boolean isValidLandline(String input) {
		String normalized = normalize(input);
		if (normalized == null) {
			return false;
		}
		if (normalized.startsWith("02")) {
			int subscriberLength = normalized.length() - 2;
			return subscriberLength == 7 || subscriberLength == 8;
		}
		if (normalized.length() < 10) {
			return false;
		}
		String areaCode = normalized.substring(0, 3);
		if (!AREA_CODES.contains(areaCode)) {
			return false;
		}
		int subscriberLength = normalized.length() - 3;
		return subscriberLength == 7 || subscriberLength == 8;
	}

	public static boolean isValid(String input) {
		return isValidMobile(input) || isValidLandline(input);
	}

	/**
	 * 유효한 번호만 하이픈 형식으로 돌려준다. 유효하지 않으면 null.
	 */
	public static String format(String input) {
		String normalized = normalize(input);
		if (normalized == null) {
			return null;
		}
		if (isValidMobile(normalized)) {
			int subscriberLength = normalized.length() - 3;
			return normalized.substring(0, 3) + "-"
					+ normalized.substring(3, 3 + subscriberLength - 4) + "-"
					+ normalized.substring(3 + subscriberLength - 4);
		}
		if (isValidLandline(normalized)) {
			int areaLength = normalized.startsWith("02") ? 2 : 3;
			int subscriberLength = normalized.length() - areaLength;
			return normalized.substring(0, areaLength) + "-"
					+ normalized.substring(areaLength, areaLength + subscriberLength - 4) + "-"
					+ normalized.substring(areaLength + subscriberLength - 4);
		}
		return null;
	}

	/**
	 * 가운데 자리를 별표로 가린다. 유효하지 않으면 null.
	 */
	public static String mask(String input) {
		String formatted = format(input);
		if (formatted == null) {
			return null;
		}
		String[] parts = formatted.split("-");
		if (parts.length != 3) {
			return formatted;
		}
		StringBuilder masked = new StringBuilder(parts[1].length());
		for (int i = 0; i < parts[1].length(); i++) {
			masked.append('*');
		}
		return parts[0] + "-" + masked.toString() + "-" + parts[2];
	}
}
