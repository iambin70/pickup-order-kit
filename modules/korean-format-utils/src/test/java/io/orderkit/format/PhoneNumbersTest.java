package io.orderkit.format;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhoneNumbersTest {

	@Test
	public void normalizesInternationalPrefix() {
		assertEquals("01012345678", PhoneNumbers.normalize("+82 10-1234-5678"));
		assertEquals("01012345678", PhoneNumbers.normalize("+8201012345678"));
		assertEquals("0212345678", PhoneNumbers.normalize("+82 2-1234-5678"));
		assertEquals("01012345678", PhoneNumbers.normalize("0082 10 1234 5678"));
	}

	@Test
	public void validatesMobileNumbers() {
		assertTrue(PhoneNumbers.isValidMobile("010-1234-5678"));
		assertTrue(PhoneNumbers.isValidMobile("011-123-4567"));
		assertTrue(PhoneNumbers.isValidMobile("019-1234-5678"));
		assertFalse(PhoneNumbers.isValidMobile("010-123-4567"));
		assertFalse(PhoneNumbers.isValidMobile("015-1234-5678"));
		assertFalse(PhoneNumbers.isValidMobile("02-1234-5678"));
	}

	@Test
	public void validatesLandlineNumbers() {
		assertTrue(PhoneNumbers.isValidLandline("02-123-4567"));
		assertTrue(PhoneNumbers.isValidLandline("02-1234-5678"));
		assertTrue(PhoneNumbers.isValidLandline("031-123-4567"));
		assertTrue(PhoneNumbers.isValidLandline("031-1234-5678"));
		assertTrue(PhoneNumbers.isValidLandline("070-1234-5678"));
		assertTrue(PhoneNumbers.isValidLandline("033-123-4567"));
		assertFalse(PhoneNumbers.isValidLandline("02-12-3456"));
		assertFalse(PhoneNumbers.isValidLandline("099-1234-5678"));
		assertFalse(PhoneNumbers.isValidLandline("010-1234-5678"));
	}

	@Test
	public void formatsValidNumbers() {
		assertEquals("010-1234-5678", PhoneNumbers.format("01012345678"));
		assertEquals("011-123-4567", PhoneNumbers.format("0111234567"));
		assertEquals("02-123-4567", PhoneNumbers.format("021234567"));
		assertEquals("02-1234-5678", PhoneNumbers.format("0212345678"));
		assertEquals("031-1234-5678", PhoneNumbers.format("03112345678"));
		assertNull(PhoneNumbers.format("not-a-number"));
	}

}
