package com.softicar.platform.core.module.user.password;

import com.softicar.platform.common.date.DayTime;
import com.softicar.platform.common.security.crypt.Apr1Crypt;
import com.softicar.platform.common.security.crypt.Bcrypt;
import com.softicar.platform.common.security.crypt.UnixCrypt;
import com.softicar.platform.core.module.test.AbstractCoreTest;
import com.softicar.platform.core.module.user.password.algorithm.AGUserPasswordAlgorithmEnum;
import org.junit.Test;

public class AGUserPasswordTest extends AbstractCoreTest {

	private static final String PASSWORD = "secret";
	private static final DayTime CREATED_AT = DayTime.fromYMD_HMS(2020, 1, 2, 3, 4, 5);
	private final AGUserPassword password;

	public AGUserPasswordTest() {

		this.password = insertPassword(insertTestUser(), PASSWORD)//
			.setCreatedAt(CREATED_AT)
			.setPolicyFulfilled(false)
			.setCompromised(true)
			.save();
	}

	@Test
	public void testRehashIfLegacyWithUnixCrypt() {

		setHash(AGUserPasswordAlgorithmEnum.UNIX_CRYPT, UnixCrypt.encryptPassword(PASSWORD));

		assertTrue(password.rehashIfLegacy(PASSWORD));

		assertBcryptHashOfPassword();
		assertOtherFieldsUnchanged();
	}

	@Test
	public void testRehashIfLegacyWithApr1() {

		setHash(AGUserPasswordAlgorithmEnum.APR_1, Apr1Crypt.encryptPassword(PASSWORD));

		assertTrue(password.rehashIfLegacy(PASSWORD));

		assertBcryptHashOfPassword();
		assertOtherFieldsUnchanged();
	}

	@Test
	public void testRehashIfLegacyWithWrongPassword() {

		String legacyHash = UnixCrypt.encryptPassword(PASSWORD);
		setHash(AGUserPasswordAlgorithmEnum.UNIX_CRYPT, legacyHash);

		assertFalse(password.rehashIfLegacy("wrong"));

		AGUserPassword reloaded = reload();
		assertEquals(AGUserPasswordAlgorithmEnum.UNIX_CRYPT.getRecord(), reloaded.getAlgorithm());
		assertEquals(legacyHash, reloaded.getEncryptedPassword());
	}

	@Test
	public void testRehashIfLegacyWithBcrypt() {

		String bcryptHash = password.getEncryptedPassword();

		assertFalse(password.rehashIfLegacy(PASSWORD));

		AGUserPassword reloaded = reload();
		assertEquals(AGUserPasswordAlgorithmEnum.BCRYPT.getRecord(), reloaded.getAlgorithm());
		assertEquals(bcryptHash, reloaded.getEncryptedPassword());
	}

	private void setHash(AGUserPasswordAlgorithmEnum algorithm, String hash) {

		password//
			.setAlgorithm(algorithm.getRecord())
			.setEncryptedPassword(hash)
			.save();
	}

	private void assertBcryptHashOfPassword() {

		AGUserPassword reloaded = reload();
		assertEquals(AGUserPasswordAlgorithmEnum.BCRYPT.getRecord(), reloaded.getAlgorithm());
		assertTrue(Bcrypt.verifyPassword(PASSWORD, reloaded.getEncryptedPassword()));
		assertTrue(reloaded.verifyPassword(PASSWORD));
	}

	private void assertOtherFieldsUnchanged() {

		AGUserPassword reloaded = assertOne(AGUserPassword.TABLE.loadAll());
		assertSame(password, reloaded);
		assertTrue(reloaded.isActive());
		assertEquals(CREATED_AT, reloaded.getCreatedAt());
		assertFalse(reloaded.isPolicyFulfilled());
		assertTrue(reloaded.isCompromised());
	}

	private AGUserPassword reload() {

		assertTrue(password.reload());
		return password;
	}
}
