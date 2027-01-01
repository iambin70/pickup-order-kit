package io.orderkit.format;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BusinessHoursTest {

	@Test
	public void normalizesTwelveHourFormats() {
		assertEquals("09:00", BusinessHours.normalizeTime("9:00 AM"));
		assertEquals("21:30", BusinessHours.normalizeTime("9:30 pm"));
		assertEquals("00:00", BusinessHours.normalizeTime("12:00 AM"));
		assertEquals("12:00", BusinessHours.normalizeTime("12:00 PM"));
		assertEquals("13:05", BusinessHours.normalizeTime("1:05 P.M."));
	}

	@Test
	public void rejectsInvalidTimes() {
		assertNull(BusinessHours.normalizeTime(null));
		assertNull(BusinessHours.normalizeTime(""));
		assertNull(BusinessHours.normalizeTime("24:00"));
		assertNull(BusinessHours.normalizeTime("9:60"));
		assertNull(BusinessHours.normalizeTime("13:00 PM"));
		assertNull(BusinessHours.normalizeTime("0:00 AM"));
		assertNull(BusinessHours.normalizeTime("abc"));
	}

	@Test
	public void checksOvernightRange() {
		TimeRange range = BusinessHours.parseRange("6:00 PM", "2:00 AM");

		assertTrue(range.isOvernight());
		assertTrue(range.isOpenAt(18 * 60));
		assertTrue(range.isOpenAt(23 * 60 + 59));
		assertTrue(range.isOpenAt(0));
		assertTrue(range.isOpenAt(1 * 60 + 59));
		assertFalse(range.isOpenAt(2 * 60));
		assertFalse(range.isOpenAt(12 * 60));
	}

}
