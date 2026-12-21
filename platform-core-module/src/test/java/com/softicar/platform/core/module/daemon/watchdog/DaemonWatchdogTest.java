package com.softicar.platform.core.module.daemon.watchdog;

import com.softicar.platform.common.core.i18n.IDisplayString;
import com.softicar.platform.common.core.i18n.LanguageEnum;
import com.softicar.platform.common.core.locale.CurrentLocale;
import com.softicar.platform.common.core.locale.ILocale;
import com.softicar.platform.common.core.locale.Locale;
import com.softicar.platform.common.core.user.CurrentBasicUser;
import com.softicar.platform.common.core.user.IBasicUser;
import com.softicar.platform.core.module.daemon.IDaemon;
import com.softicar.platform.core.module.daemon.IDaemonDefinition;
import com.softicar.platform.core.module.log.entry.point.CurrentLogDbEntryPoint;
import com.softicar.platform.core.module.test.AbstractCoreTest;
import com.softicar.platform.db.core.database.DbCurrentDatabase;
import com.softicar.platform.db.core.database.IDbDatabase;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

/**
 * @author Semsudin Mekanic
 */
public class DaemonWatchdogTest extends AbstractCoreTest {

	@Test
	public void testDaemonsDoNotActAsUserWhoStartedWatchdog() throws Exception {

		// like the request of a user who starts the watchdog on the watchdog page
		CurrentLocale.set(new Locale().setLanguage(LanguageEnum.GERMAN));
		CurrentLogDbEntryPoint.set(getClass());
		assertNotNull(CurrentBasicUser.get());

		var daemonDefinition = new ProbeDaemonDefinition();
		var watchdog = new DaemonWatchdog(List.of(daemonDefinition));
		var watchdogThread = new Thread(watchdog);
		watchdogThread.start();
		try {
			DaemonContext context = daemonDefinition.getContext().get(30, TimeUnit.SECONDS);

			assertNull(context.user());
			assertEquals(new Locale().getLanguage(), context.locale().getLanguage());
			assertTrue(context.entryPoint().isEmpty());
			assertSame(DbCurrentDatabase.get(), context.database());
		} finally {
			watchdog.terminateWatchedDaemonThreads();
			watchdogThread.interrupt();
			watchdogThread.join(30000);
		}
	}

	private record DaemonContext(IBasicUser user, ILocale locale, Optional<Class<?>> entryPoint, IDbDatabase database) {

		// nothing
	}

	private static class ProbeDaemonDefinition implements IDaemonDefinition {

		private final CompletableFuture<DaemonContext> context = new CompletableFuture<>();

		@Override
		public IDisplayString toDisplay() {

			return IDisplayString.create("Probe Daemon");
		}

		@Override
		public IDaemon create() {

			return () -> {
				context.complete(new DaemonContext(CurrentBasicUser.get(), CurrentLocale.get(), CurrentLogDbEntryPoint.get(), DbCurrentDatabase.get()));
				sleep();
			};
		}

		@Override
		public Duration getKillTimeout() {

			return Duration.ofSeconds(10);
		}

		public CompletableFuture<DaemonContext> getContext() {

			return context;
		}

		private static void sleep() {

			try {
				Thread.sleep(10);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new RuntimeException(exception);
			}
		}
	}
}
