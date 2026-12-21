package com.softicar.platform.common.network.ssh;

import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.UserInfo;
import com.softicar.platform.common.core.logging.Log;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;

/**
 * A {@link HostKeyRepository} for {@link SshHostKeyChecking#ACCEPT_NEW}.
 * <p>
 * Checks host keys against the given known host keys, and accepts and records
 * the host key of a host without any known key. A host with known keys of
 * other types only is reported as changed.
 * <p>
 * New host keys are appended to the known hosts file, so that its content and
 * format are kept. The file is created if it does not exist.
 *
 * @author Semsudin Mekanic
 */
class AcceptNewHostKeyRepository implements HostKeyRepository {

	private static final Object FILE_LOCK = new Object();
	private final HostKeyRepository knownHosts;
	private final File knownHostsFile;
	private final List<HostKey> acceptedHostKeys;

	public AcceptNewHostKeyRepository(HostKeyRepository knownHosts, File knownHostsFile) {

		this.knownHosts = knownHosts;
		this.knownHostsFile = knownHostsFile;
		this.acceptedHostKeys = new ArrayList<>();
	}

	@Override
	public int check(String host, byte[] key) {

		int result = knownHosts.check(host, key);
		if (result != NOT_INCLUDED) {
			return result;
		}

		HostKey hostKey;
		try {
			hostKey = new HostKey(host, key);
		} catch (JSchException exception) {
			// unsupported key type
			return NOT_INCLUDED;
		}

		synchronized (acceptedHostKeys) {
			if (isAccepted(hostKey)) {
				return OK;
			} else if (isKnownHost(host)) {
				// other keys are known for this host
				return CHANGED;
			} else {
				appendToKnownHostsFile(hostKey);
				acceptedHostKeys.add(hostKey);
				return OK;
			}
		}
	}

	@Override
	public void add(HostKey hostkey, UserInfo userInfo) {

		knownHosts.add(hostkey, userInfo);
	}

	@Override
	public void remove(String host, String type) {

		knownHosts.remove(host, type);
	}

	@Override
	public void remove(String host, String type, byte[] key) {

		knownHosts.remove(host, type, key);
	}

	@Override
	public String getKnownHostsRepositoryID() {

		return knownHosts.getKnownHostsRepositoryID();
	}

	@Override
	public HostKey[] getHostKey() {

		return knownHosts.getHostKey();
	}

	@Override
	public HostKey[] getHostKey(String host, String type) {

		return knownHosts.getHostKey(host, type);
	}

	private boolean isAccepted(HostKey hostKey) {

		return acceptedHostKeys
			.stream()
			.anyMatch(accepted -> accepted.getHost().equals(hostKey.getHost()) && accepted.getKey().equals(hostKey.getKey()));
	}

	private boolean isKnownHost(String host) {

		return knownHosts.getHostKey(host, null).length > 0 || acceptedHostKeys.stream().anyMatch(accepted -> accepted.getHost().equals(host));
	}

	private void appendToKnownHostsFile(HostKey hostKey) {

		String line = String.join(" ", hostKey.getHost(), hostKey.getType(), hostKey.getKey()) + "\n";
		Path path = knownHostsFile.toPath();
		synchronized (FILE_LOCK) {
			try {
				createIfMissing(path);
				if (!endsWithNewline(path)) {
					line = "\n" + line;
				}
				Files.writeString(path, line, StandardOpenOption.APPEND);
				Log.finfo("Added the %s host key of %s to %s.", hostKey.getType(), hostKey.getHost(), path);
			} catch (IOException exception) {
				// like OpenSSH, connect anyway
				Log.fwarning("Failed to add the %s host key of %s to %s: %s", hostKey.getType(), hostKey.getHost(), path, exception);
			}
		}
	}

	private static void createIfMissing(Path path) throws IOException {

		boolean posix = FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
		Path parent = path.toAbsolutePath().getParent();
		if (!Files.exists(parent)) {
			if (posix) {
				Files.createDirectories(parent, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
			} else {
				Files.createDirectories(parent);
			}
		}
		if (!Files.exists(path)) {
			if (posix) {
				Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
			} else {
				Files.createFile(path);
			}
		}
	}

	private static boolean endsWithNewline(Path path) throws IOException {

		try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
			if (file.length() == 0) {
				return true;
			}
			file.seek(file.length() - 1);
			return file.read() == '\n';
		}
	}
}
