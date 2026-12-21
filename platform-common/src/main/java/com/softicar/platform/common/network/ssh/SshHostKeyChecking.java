package com.softicar.platform.common.network.ssh;

/**
 * Defines how SSH connections check the host key of the server.
 * <p>
 * The known host keys are read from the file defined by
 * {@link SshProperties#KNOWN_HOSTS_FILE}, which uses the format of OpenSSH.
 *
 * @author Semsudin Mekanic
 * @see SshProperties#HOST_KEY_CHECKING
 */
public enum SshHostKeyChecking {

	/**
	 * Accepts every host key without checking it.
	 * <p>
	 * This is the default, for compatibility with existing installations. It
	 * does not protect against man-in-the-middle attacks.
	 */
	ACCEPT_ANY,

	/**
	 * Accepts the host keys of known hosts only if they match, and records the
	 * host key of a host without any known key.
	 * <p>
	 * This corresponds to <i>StrictHostKeyChecking=accept-new</i> of OpenSSH,
	 * except that a host with known keys of other types only is refused.
	 */
	ACCEPT_NEW,

	/**
	 * Accepts only host keys which match a known host key.
	 * <p>
	 * The keys of all hosts must be added to the known hosts file in advance.
	 */
	STRICT
}
