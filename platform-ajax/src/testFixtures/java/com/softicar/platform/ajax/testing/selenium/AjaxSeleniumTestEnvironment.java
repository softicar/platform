package com.softicar.platform.ajax.testing.selenium;

import com.softicar.platform.ajax.document.IAjaxDocument;
import com.softicar.platform.ajax.testing.AjaxTestingServlet;
import com.softicar.platform.common.core.threading.InterruptedRuntimeException;
import com.softicar.platform.common.network.url.UrlBuilder;
import com.softicar.platform.common.web.servlet.HttpServletServer;
import com.softicar.platform.common.web.servlet.HttpServletServerHandle;
import com.softicar.platform.dom.document.CurrentDomDocument;
import com.softicar.platform.dom.document.IDomDocument;
import com.softicar.platform.dom.node.IDomNode;
import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class AjaxSeleniumTestEnvironment {

	private static final Duration DEFAULT_PAGE_TIMEOUT = Duration.ofSeconds(10);
	private final Consumer<String> urlConsumer;
	private final Duration pageTimeout;
	private final Map<String, String> urlParameters;
	private final AjaxTestingServlet servlet;
	private HttpServletServerHandle serverHandle;

	public AjaxSeleniumTestEnvironment(Consumer<String> urlConsumer) {

		this(urlConsumer, DEFAULT_PAGE_TIMEOUT);
	}

	AjaxSeleniumTestEnvironment(Consumer<String> urlConsumer, Duration pageTimeout) {

		this.urlConsumer = urlConsumer;
		this.pageTimeout = pageTimeout;
		this.urlParameters = new TreeMap<>();
		this.servlet = new AjaxTestingServlet();
		this.serverHandle = null;
	}

	public void setUrlParameter(String name, String value) {

		urlParameters.put(name, value);
	}

	public <T extends IDomNode> T openTestNode(Supplier<T> factory) {

		return openTestNode(dummy -> factory.get());
	}

	@SuppressWarnings("resource")
	public <T extends IDomNode> T openTestNode(Function<IAjaxDocument, T> factory) {

		BufferedFactory<T> bufferedFactory = new BufferedFactory<>(factory);
		servlet.getStrategy().setNodeFactory(bufferedFactory);
		urlConsumer.accept(getPageUrl(getServerHandle().getConnector().getLocalPort()));
		T contentNode = bufferedFactory.waitForContentNode(pageTimeout);
		CurrentDomDocument.set(bufferedFactory.getDocument());
		return contentNode;
	}

	public void executeAfterTest() {

		if (serverHandle != null) {
			serverHandle.close();
		}
	}

	private HttpServletServerHandle getServerHandle() {

		if (serverHandle == null) {
			this.serverHandle = new HttpServletServer(servlet).setContextName("").start();
		}
		return serverHandle;
	}

	private String getPageUrl(int port) {

		return new UrlBuilder()//
			.setScheme("http")
			.setDomainName(AjaxSeleniumTestProperties.SERVER_IP.getValue())
			.setPort("" + port)
			.addParameters(urlParameters)
			.build()
			.toString();
	}

	private static class BufferedFactory<T extends IDomNode> implements Function<IAjaxDocument, IDomNode> {

		private final Function<IAjaxDocument, T> factory;
		private boolean applied;
		private T contentNode;
		private IDomDocument document;

		public BufferedFactory(Function<IAjaxDocument, T> factory) {

			this.factory = factory;
			this.applied = false;
			this.contentNode = null;
			this.document = null;
		}

		@Override
		public synchronized IDomNode apply(IAjaxDocument document) {

			try {
				this.document = document;
				return this.contentNode = factory.apply(document);
			} finally {
				this.applied = true;
				notifyAll();
			}
		}

		/**
		 * Waits until the server has built the test page with this factory.
		 * <p>
		 * Usually, the server has done so before the URL consumer returns,
		 * since the browser has loaded the page by then. This only waits if
		 * the browser has not, which happens rarely.
		 *
		 * @return the created node, or <i>null</i> if the factory threw an
		 *         exception, which tests of the error handling expect
		 */
		public synchronized T waitForContentNode(Duration timeout) {

			long deadline = System.nanoTime() + timeout.toNanos();
			while (!applied) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					throw new IllegalStateException("The test server did not build the test page within %s ms.".formatted(timeout.toMillis()));
				}
				try {
					TimeUnit.NANOSECONDS.timedWait(this, remaining);
				} catch (InterruptedException exception) {
					throw new InterruptedRuntimeException(exception);
				}
			}
			return contentNode;
		}

		public synchronized IDomDocument getDocument() {

			return document;
		}
	}
}
