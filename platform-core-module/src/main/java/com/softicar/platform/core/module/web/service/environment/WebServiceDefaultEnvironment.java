package com.softicar.platform.core.module.web.service.environment;

import com.softicar.platform.common.date.PlatformTimeZone;

public class WebServiceDefaultEnvironment implements IWebServiceEnvironment {

	@Override
	public void setupEnvironment() {

		PlatformTimeZone.setAsDefault();
	}

	@Override
	public void cleanupEnvironment() {

		// nothing to do
	}
}
