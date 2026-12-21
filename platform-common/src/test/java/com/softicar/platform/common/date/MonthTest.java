package com.softicar.platform.common.date;

import com.softicar.platform.common.testing.AbstractTest;
import org.junit.Test;

/**
 * Tests the class {@link Month}.
 *
 * @author Semsudin Mekanic
 */
public class MonthTest extends AbstractTest {

	@Test
	public void testGetYearAndIndexWithinYear() {

		Month month = Day.fromYMD(2026, 12, 21).getMonth();

		assertEquals(2026, month.getYear().getAbsoluteIndex());
		assertEquals(12, month.getIndexWithinYear());
		assertEquals("2027-01", month.getNext().toString());
	}

	@Test
	public void testGetDays() {

		assertEquals(Day.fromYMD(2024, 2, 1), Year.get(2024).getMonth(MonthName.FEBRUARY).getFirstDayInMonth());
		assertEquals(Day.fromYMD(2024, 2, 29), Year.get(2024).getMonth(MonthName.FEBRUARY).getLastDayInMonth());
		assertEquals(Day.fromYMD(2026, 2, 28), Year.get(2026).getMonth(MonthName.FEBRUARY).getDays().getLast());
	}

	@Test
	public void testGetWeeks() {

		// the weeks of a month are those with their Thursday in the month
		DateItemRange<Week> weeks = Year.get(2026).getMonth(MonthName.APRIL).getWeeks();

		assertEquals("2026-W14", weeks.getFirst().toString());
		assertEquals("2026-W18", weeks.getLast().toString());
	}
}
