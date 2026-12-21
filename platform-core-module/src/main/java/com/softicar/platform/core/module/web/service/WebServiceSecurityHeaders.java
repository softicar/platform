package com.softicar.platform.core.module.web.service;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Objects;

/**
 * Sets HTTP security headers on a response of the
 * {@link WebServiceBrokerService}.
 * <p>
 * The headers are set before the response is handed to the respective web
 * service, so a web service can replace any of them, using
 * {@link HttpServletResponse#setHeader}.
 * <p>
 * The following headers are deliberately <b>not</b> set:
 * <ul>
 * <li>A {@code Content-Security-Policy} restricting scripts, since the AJAX
 * engine evaluates JavaScript code sent by the server, and the pages contain
 * inline scripts.</li>
 * <li>{@code Strict-Transport-Security}, since TLS is usually terminated by a
 * reverse proxy, which is the right place to define it.</li>
 * </ul>
 *
 * @author Semsudin Mekanic
 */
public class WebServiceSecurityHeaders {

	/**
	 * Allows the pages to be framed only by pages of the same origin. The AJAX
	 * engine uses same-origin frames for file uploads and downloads.
	 */
	public static final String CONTENT_SECURITY_POLICY = "frame-ancestors 'self'";

	/**
	 * The legacy equivalent of {@link #CONTENT_SECURITY_POLICY}, for older
	 * browsers.
	 */
	public static final String X_FRAME_OPTIONS = "SAMEORIGIN";

	/**
	 * Prevents browsers from guessing a content type other than the declared
	 * one.
	 */
	public static final String X_CONTENT_TYPE_OPTIONS = "nosniff";

	/**
	 * Sends the referrer only to the same origin, so that URLs with secrets,
	 * e.g. password reset links, do not leak to other sites.
	 */
	public static final String REFERRER_POLICY = "same-origin";

	private static final Map<String, String> HEADERS = Map
		.of(//
			"Content-Security-Policy",
			CONTENT_SECURITY_POLICY,
			"X-Frame-Options",
			X_FRAME_OPTIONS,
			"X-Content-Type-Options",
			X_CONTENT_TYPE_OPTIONS,
			"Referrer-Policy",
			REFERRER_POLICY);

	/**
	 * Sets the security headers on the given response.
	 * <p>
	 * Existing values of these headers are replaced.
	 *
	 * @param response
	 *            the {@link HttpServletResponse} (never <i>null</i>)
	 */
	public static void apply(HttpServletResponse response) {

		Objects.requireNonNull(response);
		HEADERS.forEach(response::setHeader);
	}

	/**
	 * Returns the security headers set by {@link #apply}.
	 *
	 * @return an unmodifiable {@link Map} of header values by header name
	 *         (never <i>null</i>)
	 */
	public static Map<String, String> getHeaders() {

		return HEADERS;
	}
}
