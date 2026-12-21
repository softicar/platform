package com.softicar.platform.core.module.page.service.login;

import com.softicar.platform.ajax.request.IAjaxRequest;
import com.softicar.platform.common.date.DayTime;
import com.softicar.platform.common.security.crypt.Apr1Crypt;
import com.softicar.platform.common.security.crypt.Bcrypt;
import com.softicar.platform.common.security.crypt.UnixCrypt;
import com.softicar.platform.core.module.AGCoreModuleInstance;
import com.softicar.platform.core.module.CorePermissions;
import com.softicar.platform.core.module.maintenance.state.AGMaintenanceStateEnum;
import com.softicar.platform.core.module.test.fixture.CoreModuleTestFixtureMethods;
import com.softicar.platform.core.module.user.AGUser;
import com.softicar.platform.core.module.user.login.AGUserLoginLog;
import com.softicar.platform.core.module.user.login.failure.AGUserLoginFailureLog;
import com.softicar.platform.core.module.user.login.failure.type.AGUserLoginFailureTypeEnum;
import com.softicar.platform.core.module.user.password.AGUserPassword;
import com.softicar.platform.core.module.user.password.algorithm.AGUserPasswordAlgorithmEnum;
import com.softicar.platform.core.module.user.rule.ip.AGUserAllowedIpRule;
import com.softicar.platform.db.runtime.test.AbstractDbTest;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.Test;
import org.mockito.Mockito;

public class PageServiceLoginAuthenticatorTest extends AbstractDbTest implements CoreModuleTestFixtureMethods {

	private static final String USERNAME = "john.doe";
	private static final String PASSWORD = "secure";
	private static final String CLIENT_ADDRESS = "1.2.3.4";
	private final IAjaxRequest request;
	private final AGUser user;
	private final AGUserPassword password;

	public PageServiceLoginAuthenticatorTest() {

		this.request = Mockito.mock(IAjaxRequest.class);
		Mockito.when(request.getHttpRequest()).thenReturn(Mockito.mock(HttpServletRequest.class));
		Mockito.when(request.getHttpRequest().getRemoteAddr()).thenReturn(CLIENT_ADDRESS);

		this.user = insertUser("John", "Doe", USERNAME);
		this.password = insertPassword(user, PASSWORD);
	}

	@Test
	public void testWithTooManyLoginFailures() {

		int maximumFailureCount = PageServiceLoginAuthenticator.DEFAULT_MAXIMUM_LOGIN_FAILURES;
		for (int i = 0; i < maximumFailureCount; i++) {
			assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate(USERNAME, ""));
		}

		// please note we are using the correct username and password now
		assertException(PageServiceLoginExceptionTooManyFailedLogins.class, () -> authenticate(USERNAME, PASSWORD));
		assertCount(maximumFailureCount + 1, AGUserLoginFailureLog.TABLE.loadAll());
	}

	@Test
	public void testWithUnknownUser() {

		assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate("unknown", ""));
		assertFailureLog(AGUserLoginFailureTypeEnum.UNKNOWN_USER, "unknown");
	}

	@Test
	public void testWithIllegalClientAddress() {

		AGUserAllowedIpRule rule = new AGUserAllowedIpRule()//
			.setActive(true)
			.setName("Internal")
			.setAddresses("192.168.0.0/16")
			.save();
		user.setAllowedIpRule(rule).save();

		assertException(PageServiceLoginExceptionIllegalClientAddress.class, () -> authenticate(USERNAME, PASSWORD));
		assertFailureLog(AGUserLoginFailureTypeEnum.ILLEGAL_IP, USERNAME);
	}

	@Test
	public void testWithInactivePassword() {

		password.setActive(false).save();

		assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate(USERNAME, PASSWORD));
		assertFailureLog(AGUserLoginFailureTypeEnum.NO_ACTIVE_PASSWORD, USERNAME);
	}

	@Test
	public void testWithWrongPassword() {

		assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate(USERNAME, "wrong"));
		assertFailureLog(AGUserLoginFailureTypeEnum.WRONG_PASSWORD, USERNAME);
	}

	@Test
	public void testWithInactiveUser() {

		user.setActive(false).save();

		assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate(USERNAME, PASSWORD));
		assertFailureLog(AGUserLoginFailureTypeEnum.DISABLED_USER, USERNAME);
	}

	@Test
	public void testWithTooManyLogins() {

		int maximumLoginCount = PageServiceLoginAuthenticator.MAXIMUM_LOGINS;
		for (int i = 0; i < maximumLoginCount; i++) {
			authenticate(USERNAME, PASSWORD);
		}

		assertException(PageServiceLoginExceptionTooManyLogins.class, () -> authenticate(USERNAME, PASSWORD));
		assertFailureLog(AGUserLoginFailureTypeEnum.TOO_MANY_LOGINS, USERNAME);
	}

	@Test
	public void testWithValidUsernameAndPassword() {

		AGUser authenticatedUser = authenticate(USERNAME, PASSWORD);

		assertSame(user, authenticatedUser);
		assertLoginLog(user, password);
	}

	@Test
	public void testWithLegacyUnixCryptPassword() {

		password.setAlgorithm(AGUserPasswordAlgorithmEnum.UNIX_CRYPT.getRecord()).setEncryptedPassword(UnixCrypt.encryptPassword(PASSWORD)).save();

		assertSame(user, authenticate(USERNAME, PASSWORD));

		assertLoginLog(user, password);
		assertBcryptHash(password, PASSWORD);
	}

	@Test
	public void testWithLegacyApr1Password() {

		password.setAlgorithm(AGUserPasswordAlgorithmEnum.APR_1.getRecord()).setEncryptedPassword(Apr1Crypt.encryptPassword(PASSWORD)).save();

		assertSame(user, authenticate(USERNAME, PASSWORD));

		assertLoginLog(user, password);
		assertBcryptHash(password, PASSWORD);
	}

	@Test
	public void testWithLegacyPasswordAndWrongPassword() {

		String legacyHash = UnixCrypt.encryptPassword(PASSWORD);
		password.setAlgorithm(AGUserPasswordAlgorithmEnum.UNIX_CRYPT.getRecord()).setEncryptedPassword(legacyHash).save();

		assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate(USERNAME, "wrong"));

		assertTrue(password.reload());
		assertEquals(AGUserPasswordAlgorithmEnum.UNIX_CRYPT.getRecord(), password.getAlgorithm());
		assertEquals(legacyHash, password.getEncryptedPassword());
	}

	@Test
	public void testWithLegacyPasswordAndInactiveUser() {

		String legacyHash = UnixCrypt.encryptPassword(PASSWORD);
		password.setAlgorithm(AGUserPasswordAlgorithmEnum.UNIX_CRYPT.getRecord()).setEncryptedPassword(legacyHash).save();
		user.setActive(false).save();

		assertException(PageServiceLoginExceptionWrongUsernameOrPassword.class, () -> authenticate(USERNAME, PASSWORD));

		assertTrue(password.reload());
		assertEquals(AGUserPasswordAlgorithmEnum.UNIX_CRYPT.getRecord(), password.getAlgorithm());
		assertEquals(legacyHash, password.getEncryptedPassword());
	}

	@Test
	public void testDuringMaintenance() {

		insertMaintenanceWindow(DayTime.now(), DayTime.now(), AGMaintenanceStateEnum.IN_PROGRESS);
		assertException(PageServiceLoginExceptionMaintenanceInProgress.class, () -> authenticate(USERNAME, PASSWORD));
		assertFailureLog(AGUserLoginFailureTypeEnum.MAINTENANCE_IN_PROGRESS, USERNAME);
	}

	@Test
	public void testAsSystemAdminDuringMaintenance() {

		insertMaintenanceWindow(DayTime.now(), DayTime.now(), AGMaintenanceStateEnum.IN_PROGRESS);
		insertPermissionAssignment(user, CorePermissions.ADMINISTRATION, AGCoreModuleInstance.getInstance());

		AGUser authenticatedUser = authenticate(USERNAME, PASSWORD);
		assertSame(user, authenticatedUser);
		assertLoginLog(user, password);
	}

	private AGUser authenticate(String username, String password) {

		return new PageServiceLoginAuthenticator(request, username, password).authenticate();
	}

	private static void assertFailureLog(AGUserLoginFailureTypeEnum typeEnum, String username) {

		AGUserLoginFailureLog failureLog = assertOne(AGUserLoginFailureLog.TABLE.loadAll());
		assertEquals(typeEnum.getRecord(), failureLog.getType());
		assertEquals(username, failureLog.getUsername());
		assertEquals(CLIENT_ADDRESS, failureLog.getServerIpAddress());
		assertEquals(DayTime.now(), failureLog.getLoginAt());
	}

	private static void assertBcryptHash(AGUserPassword password, String clearTextPassword) {

		assertTrue(password.reload());
		assertEquals(AGUserPasswordAlgorithmEnum.BCRYPT.getRecord(), password.getAlgorithm());
		assertTrue(Bcrypt.verifyPassword(clearTextPassword, password.getEncryptedPassword()));
	}

	private static void assertLoginLog(AGUser user, AGUserPassword password) {

		AGUserLoginLog loginLog = assertOne(AGUserLoginLog.TABLE.loadAll());
		assertEquals(user, loginLog.getUser());
		assertEquals(password, loginLog.getPassword());
		assertEquals(DayTime.now(), loginLog.getLoginAt());
	}
}
