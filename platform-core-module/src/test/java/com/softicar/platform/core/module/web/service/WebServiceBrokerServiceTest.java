package com.softicar.platform.core.module.web.service;

import com.softicar.platform.ajax.simple.SimpleServletRequest;
import com.softicar.platform.ajax.simple.SimpleServletResponse;
import com.softicar.platform.common.core.i18n.LanguageEnum;
import com.softicar.platform.common.core.locale.CurrentLocale;
import com.softicar.platform.common.core.locale.Locale;
import com.softicar.platform.common.core.singleton.CurrentSingletonSet;
import com.softicar.platform.common.core.user.CurrentBasicUser;
import com.softicar.platform.common.core.user.IBasicUser;
import com.softicar.platform.common.testing.Asserts;
import com.softicar.platform.common.testing.IsolatedThreadRunner;
import com.softicar.platform.core.module.log.entry.point.CurrentLogDbEntryPoint;
import java.util.Optional;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * @author Semsudin Mekanic
 */
public class WebServiceBrokerServiceTest extends Asserts {

	@Test
	public void testServiceWithInheritedUser() {

		IsolatedThreadRunner.run(() -> {
			// like a pooled thread which inherited the singletons of a request
			CurrentBasicUser.set(Mockito.mock(IBasicUser.class));
			CurrentLocale.set(new Locale().setLanguage(LanguageEnum.GERMAN));
			CurrentLogDbEntryPoint.set(getClass());
			var request = new RecordingRequest();

			new WebServiceBrokerService().service(request, new SimpleServletResponse());

			assertTrue(request.isRecorded());
			assertNull(request.getUser());
			assertEquals(new Locale().getLanguage(), request.getLanguage());
			assertTrue(request.getEntryPoint().isEmpty());
			assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
		});
	}

	/**
	 * Records the singletons when the broker reads the URI, and fails the
	 * request then, since it lacks a web service UUID.
	 */
	private static class RecordingRequest extends SimpleServletRequest {

		private boolean recorded;
		private IBasicUser user;
		private LanguageEnum language;
		private Optional<Class<?>> entryPoint;

		@Override
		public String getRequestURI() {

			this.recorded = true;
			this.user = CurrentBasicUser.get();
			this.language = CurrentLocale.get().getLanguage();
			this.entryPoint = CurrentLogDbEntryPoint.get();
			return super.getRequestURI();
		}

		public boolean isRecorded() {

			return recorded;
		}

		public IBasicUser getUser() {

			return user;
		}

		public LanguageEnum getLanguage() {

			return language;
		}

		public Optional<Class<?>> getEntryPoint() {

			return entryPoint;
		}
	}
}
