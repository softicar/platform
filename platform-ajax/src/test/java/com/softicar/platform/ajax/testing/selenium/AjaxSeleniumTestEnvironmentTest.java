package com.softicar.platform.ajax.testing.selenium;

import com.softicar.platform.common.testing.AbstractTest;
import com.softicar.platform.dom.elements.DomDiv;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Test;

/**
 * Loads the test page with a plain HTTP client instead of a browser.
 *
 * @author Semsudin Mekanic
 */
public class AjaxSeleniumTestEnvironmentTest extends AbstractTest {

	private static final Duration PAGE_TIMEOUT = Duration.ofSeconds(5);
	private AjaxSeleniumTestEnvironment environment;

	@After
	public void after() {

		if (environment != null) {
			environment.executeAfterTest();
		}
	}

	@Test
	public void testOpenTestNode() {

		environment = new AjaxSeleniumTestEnvironment(this::loadPage, PAGE_TIMEOUT);

		assertOpenTestNodeReturnsCreatedNode();
	}

	@Test
	public void testOpenTestNodeWithPageLoadedAfterUrlConsumerReturned() {

		environment = new AjaxSeleniumTestEnvironment(url -> startThread(() -> {
			sleep(Duration.ofMillis(500));
			loadPage(url);
		}), PAGE_TIMEOUT);

		assertOpenTestNodeReturnsCreatedNode();
	}

	@Test
	public void testOpenTestNodeWithPageNeverLoaded() {

		environment = new AjaxSeleniumTestEnvironment(url -> {}, Duration.ofMillis(200));

		assertExceptionMessage(//
			"The test server did not build the test page within 200 ms.",
			() -> environment.openTestNode(DomDiv::new));
	}

	@Test
	public void testOpenTestNodeWithFailingFactory() {

		environment = new AjaxSeleniumTestEnvironment(this::loadPage, PAGE_TIMEOUT);

		assertNull(environment.openTestNode(() -> {
			throw new RuntimeException("expected test exception");
		}));
	}

	private void assertOpenTestNodeReturnsCreatedNode() {

		var createdNode = new AtomicReference<DomDiv>();
		DomDiv returnedNode = environment.openTestNode(() -> {
			createdNode.set(new DomDiv());
			return createdNode.get();
		});

		assertNotNull(returnedNode);
		assertSame(createdNode.get(), returnedNode);
	}

	private void loadPage(String url) {

		var request = HttpRequest.newBuilder(toLocalUri(url)).build();
		try (var client = HttpClient.newHttpClient()) {
			client.send(request, BodyHandlers.discarding());
		} catch (IOException exception) {
			throw new RuntimeException(exception);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new RuntimeException(exception);
		}
	}

	/**
	 * The test server listens on all addresses, but the JVM might not resolve
	 * {@link AjaxSeleniumTestProperties#SERVER_IP}.
	 */
	private URI toLocalUri(String url) {

		URI uri = URI.create(url);
		return URI.create("%s://127.0.0.1:%s/".formatted(uri.getScheme(), uri.getPort()));
	}

	private static void startThread(Runnable runnable) {

		Thread thread = new Thread(runnable);
		thread.setDaemon(true);
		thread.start();
	}

	private static void sleep(Duration duration) {

		try {
			Thread.sleep(duration);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new RuntimeException(exception);
		}
	}
}
