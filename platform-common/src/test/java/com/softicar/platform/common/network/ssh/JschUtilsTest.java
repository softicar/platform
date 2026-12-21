package com.softicar.platform.common.network.ssh;

import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.KeyPair;
import com.jcraft.jsch.Session;
import com.softicar.platform.common.testing.AbstractTest;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Semsudin Mekanic
 */
public class JschUtilsTest extends AbstractTest {

	private static final String HOST = "ssh.example.com";

	@Rule public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private final JSch jsch;
	private final Session session;
	private final byte[] knownKey;
	private final byte[] unknownKey;

	public JschUtilsTest() throws JSchException {

		this.jsch = new JSch();
		this.session = jsch.getSession("user", HOST, 22);
		this.knownKey = AcceptNewHostKeyRepositoryTest.generateKey(KeyPair.ED25519);
		this.unknownKey = AcceptNewHostKeyRepositoryTest.generateKey(KeyPair.ED25519);
	}

	@Test
	public void testConfigureHostKeyCheckingWithAcceptAny() throws IOException {

		JschUtils.configureHostKeyChecking(session, SshHostKeyChecking.ACCEPT_ANY, writeKnownHostsFile());

		assertEquals("no", session.getConfig("StrictHostKeyChecking"));
		assertSame(jsch.getHostKeyRepository(), session.getHostKeyRepository());
		assertEquals(0, session.getHostKeyRepository().getHostKey().length);
	}

	@Test
	public void testConfigureHostKeyCheckingWithAcceptNew() throws IOException {

		File knownHostsFile = writeKnownHostsFile();

		JschUtils.configureHostKeyChecking(session, SshHostKeyChecking.ACCEPT_NEW, knownHostsFile);

		assertEquals("yes", session.getConfig("StrictHostKeyChecking"));
		HostKeyRepository repository = session.getHostKeyRepository();
		assertTrue(repository instanceof AcceptNewHostKeyRepository);
		assertEquals(HostKeyRepository.OK, repository.check(HOST, knownKey));
		assertEquals(HostKeyRepository.CHANGED, repository.check(HOST, unknownKey));
		assertEquals(HostKeyRepository.OK, repository.check("other.example.com", unknownKey));
		assertTrue(Files.readString(knownHostsFile.toPath()).contains("other.example.com"));
	}

	@Test
	public void testConfigureHostKeyCheckingWithStrict() throws IOException {

		File knownHostsFile = writeKnownHostsFile();

		JschUtils.configureHostKeyChecking(session, SshHostKeyChecking.STRICT, knownHostsFile);

		assertEquals("yes", session.getConfig("StrictHostKeyChecking"));
		HostKeyRepository repository = session.getHostKeyRepository();
		assertNotSame(jsch.getHostKeyRepository(), repository);
		assertFalse(repository instanceof AcceptNewHostKeyRepository);
		assertEquals(HostKeyRepository.OK, repository.check(HOST, knownKey));
		assertEquals(HostKeyRepository.CHANGED, repository.check(HOST, unknownKey));
		assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("other.example.com", unknownKey));
		assertFalse(Files.readString(knownHostsFile.toPath()).contains("other.example.com"));
	}

	@Test
	public void testConfigureHostKeyCheckingWithStrictAndMissingFile() {

		File knownHostsFile = new File(temporaryFolder.getRoot(), "missing/known_hosts");

		JschUtils.configureHostKeyChecking(session, SshHostKeyChecking.STRICT, knownHostsFile);

		assertEquals(HostKeyRepository.NOT_INCLUDED, session.getHostKeyRepository().check(HOST, knownKey));
		assertFalse(knownHostsFile.exists());
	}

	@Test
	public void testPropertyNames() {

		assertEquals("com.softicar.platform.common.network.ssh.host.key.checking", SshProperties.HOST_KEY_CHECKING.getPropertyName().toString());
		assertEquals("com.softicar.platform.common.network.ssh.known.hosts.file", SshProperties.KNOWN_HOSTS_FILE.getPropertyName().toString());
	}

	private File writeKnownHostsFile() throws IOException {

		try {
			HostKey hostKey = new HostKey(HOST, knownKey);
			File file = temporaryFolder.newFile("known_hosts");
			Files.writeString(file.toPath(), hostKey.getHost() + " " + hostKey.getType() + " " + hostKey.getKey() + "\n");
			return file;
		} catch (JSchException exception) {
			throw new RuntimeException(exception);
		}
	}
}
