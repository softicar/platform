package com.softicar.platform.core.module.ajax.login;

import com.softicar.platform.ajax.simple.SimpleHttpSession;
import com.softicar.platform.ajax.simple.SimpleServletRequest;
import com.softicar.platform.ajax.simple.SimpleServletResponse;
import com.softicar.platform.common.string.charset.Charsets;
import com.softicar.platform.core.module.ajax.session.SofticarAjaxSession;
import com.softicar.platform.core.module.test.AbstractCoreTest;
import com.softicar.platform.core.module.user.AGUser;
import java.util.Base64;
import java.util.Optional;
import org.junit.Test;

public class SofticarAjaxLoginExecutorTest extends AbstractCoreTest {

	private static final String SESSION_ID = "session-id-before-login";
	private final SimpleServletRequest request;
	private final SimpleServletResponse response;
	private final SimpleHttpSession session;
	private final AGUser user;

	public SofticarAjaxLoginExecutorTest() {

		this.session = new SimpleHttpSession(SESSION_ID);
		this.request = new SimpleServletRequest().setSession(session);
		this.response = new SimpleServletResponse();
		this.user = insertPassword(insertUser("foo"), "bar").getUser();
	}

	@Test
	public void testExecuteLogin() {

		Optional<SofticarAjaxSession> ajaxSession = executeLogin("foo:bar");

		assertTrue(ajaxSession.isPresent());
		assertSame(user, ajaxSession.get().getUser());
		assertSame(ajaxSession.get(), SofticarAjaxSession.getInstance(session).get());
		assertNotEquals(SESSION_ID, session.getId());
	}

	@Test
	public void testExecuteLoginWithWrongPassword() {

		Optional<SofticarAjaxSession> ajaxSession = executeLogin("foo:wrong");

		assertTrue(ajaxSession.isEmpty());
		assertTrue(SofticarAjaxSession.getInstance(session).isEmpty());
		assertEquals(SESSION_ID, session.getId());
	}

	private Optional<SofticarAjaxSession> executeLogin(String credentials) {

		request.setHeader("Authorization", "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(Charsets.UTF8)));
		return new SofticarAjaxLoginExecutor(request, response).executeLogin();
	}
}
