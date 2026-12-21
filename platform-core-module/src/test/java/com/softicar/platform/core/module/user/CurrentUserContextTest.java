package com.softicar.platform.core.module.user;

import com.softicar.platform.common.core.i18n.LanguageEnum;
import com.softicar.platform.common.core.locale.CurrentLocale;
import com.softicar.platform.common.core.locale.Locale;
import com.softicar.platform.common.core.user.CurrentBasicUser;
import com.softicar.platform.core.module.log.entry.point.CurrentLogDbEntryPoint;
import com.softicar.platform.core.module.test.AbstractCoreTest;
import com.softicar.platform.db.core.database.DbCurrentDatabase;
import org.junit.Test;

/**
 * @author Semsudin Mekanic
 */
public class CurrentUserContextTest extends AbstractCoreTest {

	@Test
	public void testReset() {

		var database = DbCurrentDatabase.get();
		CurrentLocale.set(new Locale().setLanguage(LanguageEnum.GERMAN));
		CurrentLogDbEntryPoint.set(getClass());
		assertNotNull(CurrentBasicUser.get());

		CurrentUserContext.reset();

		assertNull(CurrentBasicUser.get());
		assertEquals(new Locale().getLanguage(), CurrentLocale.get().getLanguage());
		assertTrue(CurrentLogDbEntryPoint.get().isEmpty());
		assertSame(database, DbCurrentDatabase.get());
	}
}
