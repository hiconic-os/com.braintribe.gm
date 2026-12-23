package com.braintribe.transport.http;

import org.apache.http.protocol.HttpContext;
import org.apache.http.protocol.HttpCoreContext;

/** Request attributes consumed by the HTTP retry handler. */
public final class HttpRetryContext {
	public static final String IDEMPOTENT = "com.braintribe.transport.http.idempotent";

	/**
	 * In HttpCore 4.4, {@code doSendRequest} sets HTTP_REQ_SENT to false before writing the request header. A missing attribute therefore
	 * means that this execution has not entered HTTP request transmission. False alone is insufficient: bytes may already have been written.
	 */
	public static boolean requestTransmissionNotStarted(HttpContext context) {
		return context.getAttribute(HttpCoreContext.HTTP_REQ_SENT) == null;
	}

	private HttpRetryContext() {
	}
}
