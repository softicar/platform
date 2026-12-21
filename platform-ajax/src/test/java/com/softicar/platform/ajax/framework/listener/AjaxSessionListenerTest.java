package com.softicar.platform.ajax.framework.listener;

import com.softicar.platform.common.core.i18n.LanguageEnum;
import com.softicar.platform.common.core.locale.CurrentLocale;
import com.softicar.platform.common.core.locale.Locale;
import com.softicar.platform.common.core.singleton.CurrentSingletonSet;
import com.softicar.platform.common.core.singleton.SingletonSet;
import com.softicar.platform.common.core.singleton.SingletonSetScope;
import com.softicar.platform.common.testing.Asserts;
import com.softicar.platform.common.testing.IsolatedThreadRunner;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.mockito.Mockito;

public class AjaxSessionListenerTest extends Asserts {

	private final AjaxSessionListener listener;
	private final ServletContext context;

	public AjaxSessionListenerTest() {

		this.listener = new AjaxSessionListener();
		this.context = createContext();
	}

	@Test
	public void testSessionCreated() {

		HttpSession session = createSession("A");

		listener.sessionCreated(new HttpSessionEvent(session));

		assertEquals(List.of(session), getSessions());
	}

	@Test
	public void testSessionDestroyed() {

		HttpSession session = createSession("A");
		listener.sessionCreated(new HttpSessionEvent(session));

		listener.sessionDestroyed(new HttpSessionEvent(session));

		assertTrue(getSessions().isEmpty());
	}

	@Test
	public void testSessionIdChanged() {

		HttpSession session = createSession("A");
		HttpSession otherSession = createSession("B");
		listener.sessionCreated(new HttpSessionEvent(session));
		listener.sessionCreated(new HttpSessionEvent(otherSession));

		Mockito.when(session.getId()).thenReturn("C");
		listener.sessionIdChanged(new HttpSessionEvent(session), "A");

		assertEquals(List.of(otherSession, session), getSessions());
	}

	@Test
	public void testSessionDestroyedAfterSessionIdChanged() {

		HttpSession session = createSession("A");
		listener.sessionCreated(new HttpSessionEvent(session));
		Mockito.when(session.getId()).thenReturn("B");
		listener.sessionIdChanged(new HttpSessionEvent(session), "A");

		listener.sessionDestroyed(new HttpSessionEvent(session));

		assertTrue(getSessions().isEmpty());
	}

	@Test
	public void testEventsOutsideOfRequestsLeaveNoSingletonSet() {

		HttpSession session = createSession("A");

		// e.g. the thread of the container which destroys expired sessions
		IsolatedThreadRunner.run(() -> {
			for (Runnable event: createAllEvents(session)) {
				event.run();
				assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
			}
		});
	}

	@Test
	public void testEventsDuringRequestKeepSingletonSetOfRequest() {

		HttpSession session = createSession("A");

		IsolatedThreadRunner.run(() -> {
			try (var requestScope = new SingletonSetScope()) {
				SingletonSet requestSet = CurrentSingletonSet.get();
				CurrentLocale.set(new Locale().setLanguage(LanguageEnum.GERMAN));

				for (Runnable event: createAllEvents(session)) {
					event.run();
					assertSame(requestSet, CurrentSingletonSet.getIfPresent().get());
					assertEquals(LanguageEnum.GERMAN, CurrentLocale.get().getLanguage());
				}
			}
		});
	}

	private List<Runnable> createAllEvents(HttpSession session) {

		return List
			.of(//
				() -> listener.sessionCreated(new HttpSessionEvent(session)),
				() -> listener.sessionIdChanged(new HttpSessionEvent(session), "B"),
				() -> listener.sessionWillPassivate(new HttpSessionEvent(session)),
				() -> listener.sessionDidActivate(new HttpSessionEvent(session)),
				() -> listener.sessionDestroyed(new HttpSessionEvent(session)));
	}

	private List<HttpSession> getSessions() {

		var sessions = new ArrayList<HttpSession>();
		AjaxSessionListener.getSessions(context).forEach(sessions::add);
		return sessions;
	}

	private HttpSession createSession(String id) {

		HttpSession session = Mockito.mock(HttpSession.class);
		Mockito.when(session.getId()).thenReturn(id);
		Mockito.when(session.getServletContext()).thenReturn(context);
		return session;
	}

	private static ServletContext createContext() {

		Map<String, Object> attributes = new HashMap<>();
		ServletContext context = Mockito.mock(ServletContext.class);
		Mockito.when(context.getAttribute(Mockito.anyString())).thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));
		Mockito.doAnswer(invocation -> attributes.put(invocation.getArgument(0), invocation.getArgument(1))).when(context).setAttribute(Mockito.anyString(), Mockito.any());
		return context;
	}
}
