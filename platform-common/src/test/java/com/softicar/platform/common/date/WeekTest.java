package com.softicar.platform.common.date;

import com.softicar.platform.common.testing.AbstractTest;
import org.junit.Test;

/**
 * Tests the class {@link Week}.
 *
 * @author Semsudin Mekanic
 */
public class WeekTest extends AbstractTest {

	@Test
	public void testGetYearAndIndexWithinYear() {

		// a week belongs to the year of its Thursday
		assertEquals("2026-W52", Day.fromYMD(2026, 12, 21).getWeek().toString());
		assertEquals("2026-W53", Day.fromYMD(2027, 1, 1).getWeek().toString());
		assertEquals("2025-W01", Day.fromYMD(2024, 12, 30).getWeek().toString());
	}

	@Test
	public void testGetMonthAndIndexWithinMonth() {

		// a week belongs to the month of its Thursday
		assertWeekOfMonth("2026-01", 1, Day.fromYMD(2025, 12, 29));
		assertWeekOfMonth("2026-04", 1, Day.fromYMD(2026, 3, 30));
		assertWeekOfMonth("2026-04", 5, Day.fromYMD(2026, 4, 30));
		assertWeekOfMonth("2026-05", 4, Day.fromYMD(2026, 5, 31));
		assertWeekOfMonth("2026-06", 1, Day.fromYMD(2026, 6, 1));
	}

	@Test
	public void testGetDays() {

		Week week = Day.fromYMD(2026, 12, 23).getWeek();

		assertEquals(Day.fromYMD(2026, 12, 21), week.getDays().getFirst());
		assertEquals(Day.fromYMD(2026, 12, 24), week.getThursday());
		assertEquals(Day.fromYMD(2026, 12, 27), week.getDays().getLast());
	}

	private void assertWeekOfMonth(String expectedMonth, int expectedIndexWithinMonth, Day day) {

		assertEquals(expectedMonth, day.getWeek().getMonth().toString());
		assertEquals(expectedIndexWithinMonth, day.getWeek().getIndexWithinMonth());
	}
}
