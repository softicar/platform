package com.softicar.platform.ajax.testing.selenium.engine.common;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Ensures that the browser has loaded a page.
 * <p>
 * {@link WebDriver#get(String)} should only return after the browser loaded
 * the page. In rare cases, it returns earlier, while the browser still shows
 * the previous page.
 *
 * @author Semsudin Mekanic
 */
class AjaxSeleniumTestPageWaiter {

	private static final Duration POLLING_INTERVAL = Duration.ofMillis(10);
	private static final String STATE_SCRIPT = "return [location.href, document.readyState];";
	private final Supplier<WebDriver> webDriverSupplier;
	private String shownUrl;
	private String readyState;

	public AjaxSeleniumTestPageWaiter(Supplier<WebDriver> webDriverSupplier) {

		this.webDriverSupplier = webDriverSupplier;
		this.shownUrl = null;
		this.readyState = null;
	}

	/**
	 * Waits until the browser shows a completely loaded page from the origin
	 * of the given URL.
	 * <p>
	 * Only the origin is compared, since the browser normalizes the rest of
	 * the URL, e.g. by appending a slash.
	 *
	 * @param url
	 *            the URL of the page (never <i>null</i>)
	 * @param timeout
	 *            the maximum time to wait (never <i>null</i>)
	 * @throws org.openqa.selenium.TimeoutException
	 *             if the browser did not load the page in time
	 */
	public void waitForPage(String url, Duration timeout) {

		URI expectedUri = URI.create(url);
		new FluentWait<>(this)//
			.withTimeout(timeout)
			.pollingEvery(POLLING_INTERVAL)
			.withMessage(() -> "Expected the browser to show %s, but it shows %s (ready state: %s).".formatted(url, shownUrl, readyState))
			.until(waiter -> waiter.isPageLoaded(expectedUri));
	}

	private boolean isPageLoaded(URI expectedUri) {

		List<?> state = (List<?>) getJavascriptExecutor().executeScript(STATE_SCRIPT);
		this.shownUrl = (String) state.get(0);
		this.readyState = (String) state.get(1);
		return "complete".equals(readyState) && hasSameOrigin(URI.create(shownUrl), expectedUri);
	}

	private boolean hasSameOrigin(URI uri, URI otherUri) {

		return Objects.equals(uri.getScheme(), otherUri.getScheme())//
				&& uri.getHost() != null
				&& uri.getHost().equalsIgnoreCase(otherUri.getHost())
				&& uri.getPort() == otherUri.getPort();
	}

	private JavascriptExecutor getJavascriptExecutor() {

		return (JavascriptExecutor) webDriverSupplier.get();
	}
}
