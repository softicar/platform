package com.softicar.platform.common.core.singleton;

import com.softicar.platform.common.testing.IsolatedThreadRunner;
import java.util.function.UnaryOperator;
import org.junit.Test;

/**
 * Unit tests for {@link SingletonSetScope}.
 *
 * @author Oliver Richers
 */
public class SingletonSetScopeTest extends AbstractSingletonTest {

	@Test
	public void testWithDefaultInheritOperator() {

		singleton.set(X);

		try (SingletonSetScope scope = new SingletonSetScope()) {
			assertNull(singleton.get());
			singleton.set(Y);
			assertSame(Y, singleton.get());
		}

		assertSame(X, singleton.get());
	}

	@Test
	public void testWithIdentityInheritOperator() {

		singleton.setInheritOperator(UnaryOperator.identity());
		singleton.set(X);

		try (SingletonSetScope scope = new SingletonSetScope()) {
			assertSame(X, singleton.get());
			singleton.set(Y);
			assertSame(Y, singleton.get());
		}

		assertSame(X, singleton.get());
	}

	@Test
	public void testCloseRestoresOriginalSingletonSet() {

		try (SingletonSetScope scope = new SingletonSetScope()) {
			assertNotSame(singletonSet, CurrentSingletonSet.get());
		}

		assertSame(singletonSet, CurrentSingletonSet.getIfPresent().get());
	}

	@Test
	public void testCloseWithoutOriginalSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			try (SingletonSetScope scope = new SingletonSetScope()) {
				singleton.set(X);
				assertSame(X, singleton.get());
			}

			assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
		});
	}

	@Test
	public void testCloseWithGivenSingletonSetAndWithoutOriginalSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			SingletonSet givenSet = new SingletonSet();
			try (SingletonSetScope scope = new SingletonSetScope(givenSet)) {
				assertSame(givenSet, CurrentSingletonSet.getIfPresent().get());
			}

			assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
		});
	}

	@Test
	public void testCloseOfNestedScopesWithoutOriginalSingletonSet() {

		IsolatedThreadRunner.run(() -> {
			try (SingletonSetScope outerScope = new SingletonSetScope()) {
				singleton.setInheritOperator(UnaryOperator.identity());
				singleton.set(X);
				SingletonSet outerSet = CurrentSingletonSet.get();

				try (SingletonSetScope innerScope = new SingletonSetScope()) {
					assertSame(X, singleton.get());
					singleton.set(Y);
				}

				assertSame(outerSet, CurrentSingletonSet.getIfPresent().get());
				assertSame(X, singleton.get());
			}

			assertTrue(CurrentSingletonSet.getIfPresent().isEmpty());
		});
	}
}
