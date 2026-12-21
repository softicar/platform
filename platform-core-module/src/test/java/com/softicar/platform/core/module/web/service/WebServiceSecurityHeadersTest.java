package com.softicar.platform.core.module.web.service;

import com.softicar.platform.ajax.simple.SimpleServletRequest;
import com.softicar.platform.ajax.simple.SimpleServletResponse;
import com.softicar.platform.common.testing.Asserts;
import org.junit.Test;

public class WebServiceSecurityHeadersTest extends Asserts {

	private final SimpleServletResponse response;

	public WebServiceSecurityHeadersTest() {

		this.response = new SimpleServletResponse();
	}

	@Test
	public void testApply() {

		WebServiceSecurityHeaders.apply(response);

		assertSecurityHeaders();
	}

	@Test
	public void testApplyReplacesExistingValues() {

		response.setHeader("X-Frame-Options", "ALLOW-FROM https://example.com");
		response.setHeader("Referrer-Policy", "unsafe-url");

		WebServiceSecurityHeaders.apply(response);

		assertSecurityHeaders();
		assertEquals(1, response.getHeaders("X-Frame-Options").size());
		assertEquals(1, response.getHeaders("Referrer-Policy").size());
	}

	@Test
	public void testApplyWithNullResponse() {

		assertException(NullPointerException.class, () -> WebServiceSecurityHeaders.apply(null));
	}

	@Test
	public void testBrokerSetsHeadersEvenIfServiceFails() {

		// the request carries no service UUID, so the broker fails with an error
		new WebServiceBrokerService().service(new SimpleServletRequest(), response);

		assertTrue(response.getStatus() >= 400);
		assertSecurityHeaders();
	}

	private void assertSecurityHeaders() {

		assertEquals(4, WebServiceSecurityHeaders.getHeaders().size());
		assertEquals("frame-ancestors 'self'", response.getHeader("Content-Security-Policy"));
		assertEquals("SAMEORIGIN", response.getHeader("X-Frame-Options"));
		assertEquals("nosniff", response.getHeader("X-Content-Type-Options"));
		assertEquals("same-origin", response.getHeader("Referrer-Policy"));
	}
}
