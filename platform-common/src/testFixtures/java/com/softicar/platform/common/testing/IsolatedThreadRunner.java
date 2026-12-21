package com.softicar.platform.common.testing;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs code in a new {@link Thread} which inherits no
 * {@link InheritableThreadLocal} values, e.g. no singletons, like a pooled
 * thread of a container.
 * <p>
 * Whatever the code throws, e.g. an {@link AssertionError}, is thrown again in
 * the calling {@link Thread}.
 *
 * @author Semsudin Mekanic
 */
public class IsolatedThreadRunner {

	private static final long TIMEOUT_MILLIS = 60000;

	public static void run(Runnable runnable) {

		var throwable = new AtomicReference<Throwable>();
		var thread = new Thread(null, () -> {
			try {
				runnable.run();
			} catch (Throwable caught) {
				throwable.set(caught);
			}
		}, IsolatedThreadRunner.class.getSimpleName(), 0, false);
		thread.start();
		join(thread);

		if (throwable.get() instanceof Error error) {
			throw error;
		} else if (throwable.get() instanceof RuntimeException exception) {
			throw exception;
		} else if (throwable.get() != null) {
			throw new RuntimeException(throwable.get());
		}
	}

	private static void join(Thread thread) {

		try {
			thread.join(TIMEOUT_MILLIS);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new RuntimeException(exception);
		}
		if (thread.isAlive()) {
			throw new AssertionError("The isolated thread did not terminate within %s ms.".formatted(TIMEOUT_MILLIS));
		}
	}
}
