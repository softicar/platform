package com.softicar.platform.common.date;

import com.softicar.platform.common.testing.AbstractTest;
import java.util.TimeZone;
import org.junit.After;
import org.junit.Test;

/**
 * Tests the class {@link PlatformTimeZone}.
 *
 * @author Semsudin Mekanic
 */
public class PlatformTimeZoneTest extends AbstractTest {

	@After
	public void after() {

		PlatformTimeZone.setAsDefault();
	}

	@Test
	public void testSetAsDefault() {

		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

		PlatformTimeZone.setAsDefault();

		assertEquals("Europe/Sarajevo", TimeZone.getDefault().getID());
	}
}
