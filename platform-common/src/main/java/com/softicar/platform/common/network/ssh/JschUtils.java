package com.softicar.platform.common.network.ssh;

import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.softicar.platform.common.core.properties.SystemPropertyEnum;
import com.softicar.platform.common.network.sftp.JschRuntimeException;
import java.io.File;

public class JschUtils {

	private static final String STRICT_HOST_KEY_CHECKING = "StrictHostKeyChecking";

	public static void addPublicKeyIdentity(JSch jsch) {

		try {
			jsch.addIdentity(getPublicKeyFilePath());
		} catch (JSchException exception) {
			throw new RuntimeException(exception);
		}
	}

	/**
	 * Configures how the given {@link Session} checks the host key of the
	 * server, as defined by {@link SshProperties#HOST_KEY_CHECKING} and
	 * {@link SshProperties#KNOWN_HOSTS_FILE}.
	 * <p>
	 * Must be called before the {@link Session} connects.
	 *
	 * @param session
	 *            the {@link Session} to configure (never <i>null</i>)
	 */
	public static void configureHostKeyChecking(Session session) {

		configureHostKeyChecking(session, SshProperties.HOST_KEY_CHECKING.getValue(), SshProperties.KNOWN_HOSTS_FILE.getValue());
	}

	static void configureHostKeyChecking(Session session, SshHostKeyChecking hostKeyChecking, File knownHostsFile) {

		switch (hostKeyChecking) {
		case ACCEPT_ANY -> {
			session.setConfig(STRICT_HOST_KEY_CHECKING, "no");
		}
		case ACCEPT_NEW -> {
			session.setHostKeyRepository(new AcceptNewHostKeyRepository(loadKnownHosts(knownHostsFile), knownHostsFile));
			session.setConfig(STRICT_HOST_KEY_CHECKING, "yes");
		}
		case STRICT -> {
			session.setHostKeyRepository(loadKnownHosts(knownHostsFile));
			session.setConfig(STRICT_HOST_KEY_CHECKING, "yes");
		}
		}
	}

	private static HostKeyRepository loadKnownHosts(File knownHostsFile) {

		try {
			// a missing file yields an empty repository
			JSch jsch = new JSch();
			jsch.setKnownHosts(knownHostsFile.getPath());
			return jsch.getHostKeyRepository();
		} catch (JSchException exception) {
			throw new JschRuntimeException(exception, "Failed to read the known hosts file %s", knownHostsFile);
		}
	}

	private static String getPublicKeyFilePath() {

		return String.format("%s/.ssh/id_rsa", SystemPropertyEnum.USER_HOME.get());
	}
}
