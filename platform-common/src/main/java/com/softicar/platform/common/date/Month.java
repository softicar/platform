package com.softicar.platform.common.date;

import com.softicar.platform.common.string.Padding;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

/**
 * Represents a month.
 * <p>
 * This is not just an index of [1,12] within any year but an absolute month,
 * i.e. including the actual year.
 *
 * @author Oliver Richers
 */
public final class Month extends DateItem<Month> {

	// ******************************************************************************** //
	// * standard functions                                                           * //
	// ******************************************************************************** //

	/**
	 * Returns the month with the specified absolute index. The month with the
	 * index 0 is January of the year 0.
	 *
	 * @param index
	 *            the absolute index of the month
	 * @return the month with the specified index
	 */
	public static Month get(int index) {

		return new Month(index);
	}

	/**
	 * Returns the specified month of the specified year.
	 *
	 * @param year
	 *            the absolute index of the year
	 * @param indexWithinYear
	 *            the index of the month within the year [1,12]
	 */
	static Month get(int year, int indexWithinYear) {

		return get(year * MONTHS_PER_YEAR + indexWithinYear - 1);
	}

	/**
	 * Returns the absolute index of this month which is its distance from
	 * January of the year 0.
	 */
	@Override
	public int getAbsoluteIndex() {

		return m_index;
	}

	/**
	 * Returns the month in the specified distance from this month.
	 */
	@Override
	public Month getRelative(int distance) {

		return Month.get(m_index + distance);
	}

	// ******************************************************************************** //
	// * year functions                                                               * //
	// ******************************************************************************** //

	/**
	 * Returns the year containing this month.
	 */
	public Year getYear() {

		return Year.get(Math.floorDiv(m_index, MONTHS_PER_YEAR));
	}

	/**
	 * Returns the index of this month within its containing year.
	 *
	 * @return the relative index [1,12]
	 */
	public int getIndexWithinYear() {

		return Math.floorMod(m_index, MONTHS_PER_YEAR) + 1;
	}

	// ******************************************************************************** //
	// * week functions                                                               * //
	// ******************************************************************************** //

	/**
	 * Returns a range over all week of this month. A week belongs to this month
	 * if its Thursday belongs to the month.
	 *
	 * @return range over all weeks that belong to this month
	 */
	public DateItemRange<Week> getWeeks() {

		LocalDate firstDay = toYearMonth().atDay(1);
		Week firstWeek = Day.fromLocalDate(firstDay.with(TemporalAdjusters.firstInMonth(DayOfWeek.THURSDAY))).getWeek();
		Week lastWeek = Day.fromLocalDate(firstDay.with(TemporalAdjusters.lastInMonth(DayOfWeek.THURSDAY))).getWeek();
		return new DateItemRange<>(firstWeek, lastWeek);
	}

	// ******************************************************************************** //
	// * day functions                                                                * //
	// ******************************************************************************** //

	/**
	 * Returns a range over all days of this month.
	 *
	 * @return a range over all days
	 */
	public DateItemRange<Day> getDays() {

		return new DateItemRange<>(getFirstDayInMonth(), getLastDayInMonth());
	}

	/**
	 * Returns first day in this month.
	 *
	 * @return a first day of month
	 */
	public Day getFirstDayInMonth() {

		return Day.fromLocalDate(toYearMonth().atDay(1));
	}

	/**
	 * Returns last day in this month.
	 *
	 * @return a last day of month
	 */
	public Day getLastDayInMonth() {

		return Day.fromLocalDate(toYearMonth().atEndOfMonth());
	}

	// ******************************************************************************** //
	// * misc functions                                                               * //
	// ******************************************************************************** //

	/**
	 * Returns the name of this month.
	 *
	 * @return the name of this month
	 */
	public MonthName getName() {

		return MonthName.get(getIndexWithinYear());
	}

	/**
	 * Returns a string in the format YYYY-MM.
	 */
	@Override
	public String toString() {

		return getYear() + "-" + Padding.padLeft("" + getIndexWithinYear(), '0', 2);
	}

	public String toMMString() {

		if (getIndexWithinYear() < 10) {
			return "0" + getIndexWithinYear();
		} else {
			return "" + getIndexWithinYear();
		}
	}

	public String toYYMMString() {

		return getYear().toYYString() + toMMString();
	}

	// ******************************************************************************** //
	// * private stuff                                                                * //
	// ******************************************************************************** //

	private Month(int index) {

		m_index = index;
	}

	private YearMonth toYearMonth() {

		return YearMonth.of(getYear().getAbsoluteIndex(), getIndexWithinYear());
	}

	private final int m_index; // absolute index of this month
	private static final int MONTHS_PER_YEAR = 12;
}
