package com.softicar.platform.common.network.ssh;

import com.softicar.platform.common.core.properties.IProperty;
import com.softicar.platform.common.core.properties.PropertyFactory;
import com.softicar.platform.common.core.properties.SofticarConfiguration;
import java.io.File;

/**
 * The configuration properties of SSH and SFTP connections.
 *
 * @author Semsudin Mekanic
 */
public interface SshProperties {

	PropertyFactory FACTORY = SofticarConfiguration.createPropertyFactory(SshProperties.class.getPackageName());

	/**
	 * How SSH connections check the host key of the server:
	 * <i>ACCEPT_ANY</i> (the default), <i>ACCEPT_NEW</i> or <i>STRICT</i>.
	 *
	 * @see SshHostKeyChecking
	 */
	IProperty<SshHostKeyChecking> HOST_KEY_CHECKING = FACTORY
		.createEnumProperty(SshHostKeyChecking.class, "host.key.checking", SshHostKeyChecking.ACCEPT_ANY);

	/**
	 * The file of the known host keys, in the format of OpenSSH.
	 * <p>
	 * Defaults to the known hosts file of OpenSSH. It is not used if
	 * {@link #HOST_KEY_CHECKING} is <i>ACCEPT_ANY</i>.
	 */
	IProperty<File> KNOWN_HOSTS_FILE = FACTORY.createFileProperty("known.hosts.file", "~/.ssh/known_hosts");
}
