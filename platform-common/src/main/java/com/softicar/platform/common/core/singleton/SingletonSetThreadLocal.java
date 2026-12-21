package com.softicar.platform.common.core.singleton;

/**
 * An {@link InheritableThreadLocal} used in {@link CurrentSingletonSet}.
 * <p>
 * A {@link Thread} has no {@link SingletonSet} until one is set, so the value
 * may be <i>null</i>. A child {@link Thread} inherits a copy of the
 * {@link SingletonSet} of its parent, if the parent has one.
 *
 * @author Oliver Richers
 */
class SingletonSetThreadLocal extends InheritableThreadLocal<SingletonSet> {

	@Override
	protected SingletonSet childValue(SingletonSet parentSet) {

		return parentSet != null? new SingletonSet(parentSet) : null;
	}
}
