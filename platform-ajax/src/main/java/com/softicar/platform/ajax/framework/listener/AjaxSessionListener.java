package com.softicar.platform.ajax.framework.listener;

import com.softicar.platform.common.core.logging.Log;
import com.softicar.platform.common.core.singleton.SingletonSetScope;
import com.softicar.platform.common.core.utils.CastUtils;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import jakarta.servlet.ServletContext;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionActivationListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionIdListener;
import jakarta.servlet.http.HttpSessionListener;

/**
 * This class listens to session events and puts the session on creation and/or
 * activation into a map. This map is saved as attribute of the ServletContext.
 * <p>
 * The map is keyed by session ID. When the ID of a session changes, e.g. upon
 * login, the session is moved to its new key.
 * <p>
 * The container may call the event functions outside of requests, e.g. when a
 * session expires, so they use a {@link SingletonSetScope}. This way, the
 * threads of the container keep no singletons.
 *
 * @author Oliver Richers
 */
@WebListener
public class AjaxSessionListener implements HttpSessionListener, HttpSessionIdListener, HttpSessionActivationListener, Serializable {

	private static final String ATTRIBUTE_NAME = AjaxSessionListener.class.getCanonicalName();

	// ******************************************************************************** //
	// * event functions * //
	// ******************************************************************************** //

	@Override
	public void sessionCreated(HttpSessionEvent sessionEvent) {

		try (var scope = new SingletonSetScope()) {
			HttpSession session = sessionEvent.getSession();
			Log.finfo("SESSION CREATED: %s", session.getId());
			putSessionIntoMap(session);
			addThisToSession(session);
		}
	}

	@Override
	public void sessionDestroyed(HttpSessionEvent sessionEvent) {

		try (var scope = new SingletonSetScope()) {
			HttpSession session = sessionEvent.getSession();
			Log.finfo("SESSION DESTROYED: %s", session.getId());
			removeSessionFromMap(session);
		}
	}

	@Override
	public void sessionIdChanged(HttpSessionEvent sessionEvent, String oldSessionId) {

		try (var scope = new SingletonSetScope()) {
			HttpSession session = sessionEvent.getSession();
			// the new ID is not logged, since it authenticates the user from now on
			Log.finfo("SESSION ID CHANGED: %s", oldSessionId);
			ServletContext context = session.getServletContext();
			synchronized (context) {
				Map<String, HttpSession> sessionMap = getSessionMap(context);
				sessionMap.remove(oldSessionId);
				sessionMap.put(session.getId(), session);
			}
		}
	}

	@Override
	public void sessionDidActivate(HttpSessionEvent sessionEvent) {

		try (var scope = new SingletonSetScope()) {
			HttpSession session = sessionEvent.getSession();
			putSessionIntoMap(session);
			addThisToSession(session);

			Log.finfo("SESSION DID ACTIVATE: %s", session.getId());
		}
	}

	@Override
	public void sessionWillPassivate(HttpSessionEvent sessionEvent) {

		try (var scope = new SingletonSetScope()) {
			HttpSession session = sessionEvent.getSession();
			removeSessionFromMap(session);

			Log.finfo("SESSION WILL PASSIVATE: %s", session.getId());
		}
	}

	// ******************************************************************************** //
	// * get sessions function * //
	// ******************************************************************************** //

	/**
	 * Returns a new list of sessions objects.
	 */
	public static Iterable<HttpSession> getSessions(ServletContext context) {

		synchronized (context) {
			ArrayList<HttpSession> sessions = new ArrayList<>();
			sessions.addAll(getSessionMap(context).values());
			return sessions;
		}
	}

	// ******************************************************************************** //
	// * private functions * //
	// ******************************************************************************** //

	private static Map<String, HttpSession> getSessionMap(ServletContext context) {

		Map<String, HttpSession> sessionMap = CastUtils.cast(context.getAttribute(ATTRIBUTE_NAME));
		if (sessionMap == null) {
			context.setAttribute(ATTRIBUTE_NAME, sessionMap = new TreeMap<>());
		}
		return sessionMap;
	}

	private static void putSessionIntoMap(HttpSession session) {

		ServletContext context = session.getServletContext();
		synchronized (context) {
			getSessionMap(context).put(session.getId(), session);
		}
	}

	private static void removeSessionFromMap(HttpSession session) {

		ServletContext context = session.getServletContext();
		synchronized (context) {
			getSessionMap(context).remove(session.getId());
		}
	}

	/**
	 * This function adds this listener as attribute to the session.
	 * <p>
	 * If you don't do this, the listener will not receive session passivation
	 * or activation events.
	 */
	private void addThisToSession(HttpSession session) {

		session.setAttribute(ATTRIBUTE_NAME, this);
	}
}
