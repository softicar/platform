package com.softicar.platform.common.core.singleton;

import java.util.ArrayList;

/**
 * This class can be used to control {@link CurrentSingletonSet}.
 * <p>
 * This class should only be used in a try block to ensure proper restoration of
 * the original value of {@link CurrentSingletonSet}. If the current
 * {@link Thread} had no {@link SingletonSet} before, it has none afterwards
 * either, so that pooled threads keep no state between their tasks.
 *
 * @author Oliver Richers
 */
public class SingletonSetScope implements AutoCloseable {

	private final SingletonSet singletonSet;
	private final SingletonSet originalSet;

	/**
	 * Activates a new {@link SingletonSet} which inherits its values from the
	 * {@link SingletonSet} returned by {@link CurrentSingletonSet#get}.
	 */
	public SingletonSetScope() {

		this(new SingletonSet(CurrentSingletonSet.getIfPresent().orElse(null)));
	}

	/**
	 * Activates the given {@link SingletonSet}.
	 *
	 * @param singletonSet
	 *            the {@link SingletonSet} to activate (never null)
	 */
	public SingletonSetScope(SingletonSet singletonSet) {

		this.singletonSet = singletonSet;
		this.originalSet = CurrentSingletonSet.getIfPresent().orElse(null);

		CurrentSingletonSet.set(singletonSet);
	}

	/**
	 * Restores the originally active {@link SingletonSet}, or removes the
	 * current {@link SingletonSet} if there was none.
	 */
	@Override
	public void close() {

		// copying singletons to prevent potential concurrent modification
		new ArrayList<>(singletonSet.getSingletons()).forEach(this::callCloseHandler);

		if (originalSet != null) {
			CurrentSingletonSet.set(originalSet);
		} else {
			CurrentSingletonSet.remove();
		}
	}

	private <T> void callCloseHandler(Singleton<T> singleton) {

		T value = singletonSet.getSingletonValue(singleton);
		if (value != null) {
			singleton.callScopeCloseHandler(value);
		}
	}
}
