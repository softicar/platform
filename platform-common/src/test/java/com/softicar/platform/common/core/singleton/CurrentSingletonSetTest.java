package com.softicar.platform.common.core.singleton;

import com.softicar.platform.common.core.threading.Threads;
import com.softicar.platform.common.testing.IsolatedThreadRunner;
import java.util.function.UnaryOperator;
import org.junit.Test;

/**
 * Unit tests for {@link CurrentSingletonSet}.
 * <p>
 * This class implicitly tests {@link SingletonSetThreadLocal}.
 *
 * @author Oliver Richers
 */
public class CurrentSingletonSetTest extends AbstractSingletonTest {

	@Test
	public void testGet() {

		assertSame(singletonSet, CurrentSingletonSet.get());
	}

	@Test(expected = Exception.class)
	public void testSetWithNull() {

		CurrentSingletonSet.set(null);
	}

	@Test
	public void testGetIfPresent() {

		assertSame(singletonSet, CurrentSingletonSet.getIfPresent().get());
	}

	@Test
	public void testGetIfPresentWithoutSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
			assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
		});
	}

	@Test
	public void testGetWithoutSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			SingletonSet created = CurrentSingletonSet.get();
			assertSame(created, CurrentSingletonSet.get());
			assertSame(created, CurrentSingletonSet.getIfPresent().get());
		});
	}

	@Test
	public void testRemove() {

		CurrentSingletonSet.remove();

		assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
	}

	@Test
	public void testChildThreadOfThreadWithoutSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			// looking for a singleton set must not give child threads one
			CurrentSingletonSet.getIfPresent();

			ChildRunnable runnable = new ChildRunnable().runAndJoin();

			assertFalse(runnable.hadSingletonSet());
		});
	}

	@Test
	public void testChildThreadOfThreadWithRemovedSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			singleton.set(X);
			CurrentSingletonSet.remove();

			ChildRunnable runnable = new ChildRunnable().runAndJoin();

			assertFalse(runnable.hadSingletonSet());
		});
	}

	@Test
	public void testWithIdentityInheritOperatorAndChildThread() {

		singleton.setInheritOperator(UnaryOperator.identity());
		singleton.set(X);

		ChildRunnable runnable = new ChildRunnable().runAndJoin();

		assertNotSame(singletonSet, runnable.getSingletonSet());
		assertSame(X, runnable.getSingletonSet().getSingletonValue(singleton));
	}

	private static class ChildRunnable implements Runnable {

		private volatile SingletonSet singletonSet;
		private volatile boolean hadSingletonSet;

		@Override
		public void run() {

			this.hadSingletonSet = CurrentSingletonSet.getIfPresent().isPresent();
			this.singletonSet = CurrentSingletonSet.get();
		}

		public boolean hadSingletonSet() {

			return hadSingletonSet;
		}

		public SingletonSet getSingletonSet() {

			return singletonSet;
		}

		private ChildRunnable runAndJoin() {

			Thread thread = new Thread(this);
			thread.start();
			Threads.join(thread);

			return this;
		}
	}
}
