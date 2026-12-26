package com.softicar.platform.ajax.testing.selenium.engine.common;

import com.softicar.platform.ajax.testing.selenium.engine.level.low.AbstractAjaxSeleniumLowLevelTest;
import com.softicar.platform.dom.elements.DomDiv;
import java.net.URI;
import java.time.Duration;
import org.junit.Test;
import org.openqa.selenium.TimeoutException;

/**
 * @author Semsudin Mekanic
 */
public class AjaxSeleniumTestPageWaiterTest extends AbstractAjaxSeleniumLowLevelTest {

	private static final Duration WAIT_TIMEOUT = Duration.ofSeconds(1);
	private final String loadedUrl;

	public AjaxSeleniumTestPageWaiterTest() {

		openTestNode(DomDiv::new);
		this.loadedUrl = getTestEngine().getCurrentUrl();
	}

	@Test
	public void testWaitForPage() {

		executeWaiter(loadedUrl);
	}

	@Test
	public void testWaitForPageWithoutTrailingSlash() {

		executeWaiter(loadedUrl.replaceAll("/$", ""));
	}

	@Test
	public void testWaitForPageWithOtherPort() {

		URI uri = URI.create(loadedUrl);
		String otherUrl = "%s://%s:%s/".formatted(uri.getScheme(), uri.getHost(), uri.getPort() + 1);

		TimeoutException exception = assertThrows(TimeoutException.class, () -> executeWaiter(otherUrl));

		assertContains("Expected the browser to show %s, but it shows %s (ready state: complete).".formatted(otherUrl, loadedUrl), exception.getMessage());
	}

	private void executeWaiter(String url) {

		new AjaxSeleniumTestPageWaiter(getTestEngine()::getWebDriver)//
			.waitForPage(url, WAIT_TIMEOUT);
	}
}
