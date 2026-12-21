package com.softicar.platform.common.date;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * The time zone in which {@link Day} and {@link DayTime} are converted from
 * and to points in time.
 * <p>
 * {@link Day}, {@link Week}, {@link Month} and {@link Year} set this time zone
 * as the default time zone of the JVM when they are loaded, see
 * {@link #setAsDefault()}.
 *
 * @author Semsudin Mekanic
 */
public final class PlatformTimeZone {

	public static final ZoneId ZONE_ID = ZoneId.of("Europe/Sarajevo");
	private static final TimeZone TIME_ZONE = TimeZone.getTimeZone(ZONE_ID);

	private PlatformTimeZone() {

		// only static members
	}

	/**
	 * Sets this time zone as the default time zone of the JVM.
	 * <p>
	 * Code that relies on the default time zone, like JDBC drivers converting
	 * DATE and DATETIME values, then works in the same time zone as
	 * {@link Day} and {@link DayTime}.
	 */
	public static void setAsDefault() {

		TimeZone.setDefault(TimeZone.getTimeZone(ZONE_ID));
	}

	/**
	 * Converts the given day and time of the day into milliseconds since the
	 * epoch.
	 * <p>
	 * This and {@link #toDayTime(long)} use a {@link GregorianCalendar} on
	 * purpose, not {@link java.time.ZonedDateTime}: they then convert like
	 * {@link java.util.Date}, {@link java.text.SimpleDateFormat} and JDBC
	 * drivers, e.g. the one of MariaDB, which use the Julian calendar before
	 * 1582-10-15 and no local mean time (before 1884 in Europe/Sarajevo). With
	 * {@link java.time.ZonedDateTime}, a DATE 0001-01-01 read from MariaDB
	 * would become 0000-12-30.
	 *
	 * @param day
	 *            the day (never <i>null</i>)
	 * @param secondsOfDay
	 *            the seconds since the beginning of the day; values outside
	 *            of [0, 86399] move into the previous or following days
	 */
	static long toEpochMilli(Day day, int secondsOfDay) {

		LocalDate date = day.toLocalDate();
		Calendar calendar = new GregorianCalendar(TIME_ZONE);
		calendar.clear();
		calendar.set(date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth(), 0, 0, secondsOfDay);
		return calendar.getTimeInMillis();
	}

	/**
	 * Converts the given milliseconds since the epoch into a {@link DayTime},
	 * without fractions of seconds. See {@link #toEpochMilli(Day, int)} for why
	 * this uses a {@link GregorianCalendar}.
	 */
	static DayTime toDayTime(long epochMilli) {

		Calendar calendar = new GregorianCalendar(TIME_ZONE);
		calendar.setTimeInMillis(epochMilli);
		Day day = Day.fromYMD(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH));
		int secondsOfDay = (calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)) * 60 + calendar.get(Calendar.SECOND);
		return DayTime.fromDayAndSeconds(day, secondsOfDay);
	}
}
