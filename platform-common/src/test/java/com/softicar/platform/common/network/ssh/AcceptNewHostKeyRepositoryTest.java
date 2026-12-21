package com.softicar.platform.common.network.ssh;

import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.KeyPair;
import com.softicar.platform.common.testing.AbstractTest;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Semsudin Mekanic
 */
public class AcceptNewHostKeyRepositoryTest extends AbstractTest {

	private static final String HOST = "ssh.example.com";
	private static final String OTHER_HOST = "other.example.com";

	@Rule public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private final byte[] ed25519Key;
	private final byte[] otherEd25519Key;
	private final byte[] rsaKey;
	private File knownHostsFile;

	public AcceptNewHostKeyRepositoryTest() {

		this.ed25519Key = generateKey(KeyPair.ED25519);
		this.otherEd25519Key = generateKey(KeyPair.ED25519);
		this.rsaKey = generateKey(KeyPair.RSA);
	}

	@Test
	public void testCheckWithNewHost() throws IOException {

		knownHostsFile = new File(temporaryFolder.getRoot(), "ssh/known_hosts");

		assertEquals(HostKeyRepository.OK, createRepository().check(HOST, ed25519Key));

		assertEquals(line(HOST, ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithNewHostCreatesFileWithPrivatePermissions() throws IOException {

		Assume.assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
		knownHostsFile = new File(temporaryFolder.getRoot(), "ssh/known_hosts");

		createRepository().check(HOST, ed25519Key);

		assertEquals("rwx------", PosixFilePermissions.toString(Files.getPosixFilePermissions(knownHostsFile.getParentFile().toPath())));
		assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(knownHostsFile.toPath())));
	}

	@Test
	public void testCheckWithNewHostAndPort() throws IOException {

		knownHostsFile = new File(temporaryFolder.getRoot(), "known_hosts");

		assertEquals(HostKeyRepository.OK, createRepository().check("[" + HOST + "]:2222", ed25519Key));

		assertEquals(line("[" + HOST + "]:2222", ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithNewHostTwice() throws IOException {

		knownHostsFile = new File(temporaryFolder.getRoot(), "known_hosts");
		var repository = createRepository();

		assertEquals(HostKeyRepository.OK, repository.check(HOST, ed25519Key));
		assertEquals(HostKeyRepository.OK, repository.check(HOST, ed25519Key));

		assertEquals(line(HOST, ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithNewHostKeepsContent() throws IOException {

		knownHostsFile = writeKnownHostsFile("# comment\n" + line(OTHER_HOST, rsaKey));

		assertEquals(HostKeyRepository.OK, createRepository().check(HOST, ed25519Key));

		assertEquals("# comment\n" + line(OTHER_HOST, rsaKey) + line(HOST, ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithNewHostAndFileWithoutFinalNewline() throws IOException {

		knownHostsFile = writeKnownHostsFile("# comment");

		assertEquals(HostKeyRepository.OK, createRepository().check(HOST, ed25519Key));

		assertEquals("# comment\n" + line(HOST, ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithKnownKey() throws IOException {

		knownHostsFile = writeKnownHostsFile(line(HOST, ed25519Key));

		assertEquals(HostKeyRepository.OK, createRepository().check(HOST, ed25519Key));

		assertEquals(line(HOST, ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithChangedKey() throws IOException {

		knownHostsFile = writeKnownHostsFile(line(HOST, ed25519Key));

		assertEquals(HostKeyRepository.CHANGED, createRepository().check(HOST, otherEd25519Key));

		assertEquals(line(HOST, ed25519Key), readKnownHostsFile());
	}

	@Test
	public void testCheckWithKeyOfOtherTypeThanKnownKey() throws IOException {

		knownHostsFile = writeKnownHostsFile(line(HOST, rsaKey));

		assertEquals(HostKeyRepository.CHANGED, createRepository().check(HOST, ed25519Key));

		assertEquals(line(HOST, rsaKey), readKnownHostsFile());
	}

	@Test
	public void testCheckWithChangedKeyAfterRecording() {

		knownHostsFile = new File(temporaryFolder.getRoot(), "known_hosts");
		createRepository().check(HOST, ed25519Key);

		var repository = createRepository();

		assertEquals(HostKeyRepository.OK, repository.check(HOST, ed25519Key));
		assertEquals(HostKeyRepository.CHANGED, repository.check(HOST, otherEd25519Key));
	}

	@Test
	public void testCheckWithChangedKeyAfterRecordingInSameRepository() {

		knownHostsFile = new File(temporaryFolder.getRoot(), "known_hosts");
		var repository = createRepository();
		repository.check(HOST, ed25519Key);

		assertEquals(HostKeyRepository.CHANGED, repository.check(HOST, otherEd25519Key));
	}

	@Test
	public void testCheckWithUnwritableFile() throws IOException {

		knownHostsFile = writeKnownHostsFile(line(OTHER_HOST, rsaKey));
		Assume.assumeTrue(knownHostsFile.setWritable(false) && !Files.isWritable(knownHostsFile.toPath()));

		assertEquals(HostKeyRepository.OK, createRepository().check(HOST, ed25519Key));

		assertEquals(line(OTHER_HOST, rsaKey), readKnownHostsFile());
	}

	private AcceptNewHostKeyRepository createRepository() {

		try {
			JSch jsch = new JSch();
			jsch.setKnownHosts(knownHostsFile.getPath());
			return new AcceptNewHostKeyRepository(jsch.getHostKeyRepository(), knownHostsFile);
		} catch (JSchException exception) {
			throw new RuntimeException(exception);
		}
	}

	private File writeKnownHostsFile(String content) throws IOException {

		File file = temporaryFolder.newFile("known_hosts");
		Files.writeString(file.toPath(), content);
		return file;
	}

	private String readKnownHostsFile() throws IOException {

		return Files.readString(knownHostsFile.toPath());
	}

	private static String line(String host, byte[] key) {

		try {
			HostKey hostKey = new HostKey(host, key);
			return hostKey.getHost() + " " + hostKey.getType() + " " + hostKey.getKey() + "\n";
		} catch (JSchException exception) {
			throw new RuntimeException(exception);
		}
	}

	static byte[] generateKey(int type) {

		try {
			return KeyPair.genKeyPair(new JSch(), type, type == KeyPair.RSA? 2048 : 0).getPublicKeyBlob();
		} catch (JSchException exception) {
			throw new RuntimeException(exception);
		}
	}
}
