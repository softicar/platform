package com.softicar.platform.core.module.user;

import com.softicar.platform.common.core.locale.CurrentLocale;
import com.softicar.platform.core.module.log.entry.point.CurrentLogDbEntryPoint;

/**
 * Resets the singletons which describe the user and the request of the current
 * {@link Thread}: the current user, locale and log entry point.
 * <p>
 * A new {@link Thread} inherits these singletons from the {@link Thread} that
 * creates it, e.g. from a request. Entry points like requests and daemons reset
 * them, so that they never act as another user.
 *
 * @author Semsudin Mekanic
 */
public final class CurrentUserContext {

	private CurrentUserContext() {

		// only static members
	}

	/**
	 * Resets the current user to the system user, and the current locale and
	 * log entry point to their defaults.
	 */
	public static void reset() {

		CurrentUser.reset();
		CurrentLocale.set(null);
		CurrentLogDbEntryPoint.set(null);
	}
}
