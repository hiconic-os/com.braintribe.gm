package com.braintribe.transport.http;

import java.net.UnknownHostException;
import java.net.SocketException;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.apache.http.NoHttpResponseException;
import org.apache.http.message.BasicHttpRequest;
import org.apache.http.protocol.BasicHttpContext;
import org.apache.http.protocol.HttpContext;
import org.apache.http.protocol.HttpCoreContext;
import org.junit.Test;

public class IdempotentHttpRequestRetryHandlerTest {
	private final IdempotentHttpRequestRetryHandler handler = new IdempotentHttpRequestRetryHandler(null, 3);
	private final NoHttpResponseException noResponse = new NoHttpResponseException("No response");

	@Test
	public void postRequiresExplicitIdempotency() {
		HttpContext context = context("POST", false);
		assertFalse(handler.retryRequest(noResponse, 1, context));
		context.setAttribute(HttpRetryContext.IDEMPOTENT, true);
		assertTrue(handler.retryRequest(noResponse, 1, context));
		assertTrue(handler.retryRequest(noResponse, 3, context));
		assertFalse(handler.retryRequest(noResponse, 4, context));
	}

	@Test
	public void httpMethodAloneDoesNotAssertBusinessIdempotency() {
		assertFalse(handler.retryRequest(noResponse, 1, context("GET", false)));
		assertTrue(handler.retryRequest(noResponse, 1, context("GET", true)));
	}

	@Test
	public void unmarkedRequestRetriesOnlyBeforeTransmissionStarts() {
		HttpContext context = context("POST", false);
		context.removeAttribute(HttpCoreContext.HTTP_REQ_SENT);
		assertTrue(handler.retryRequest(noResponse, 1, context));
		assertFalse(handler.retryRequest(noResponse, 4, context));

		context.setAttribute(HttpCoreContext.HTTP_REQ_SENT, Boolean.FALSE);
		assertFalse(handler.retryRequest(noResponse, 1, context));
	}

	@Test
	public void legacyHandlerAlsoRetriesOnlyWhenTransmissionCannotHaveStarted() {
		StaleAwareHttpRequestRetryHandler legacy = new StaleAwareHttpRequestRetryHandler(null);
		HttpContext context = context("POST", false);
		context.removeAttribute(HttpCoreContext.HTTP_REQ_SENT);
		assertTrue(legacy.retryRequest(new UnknownHostException("unresolved"), 1, context));
		context.setAttribute(HttpCoreContext.HTTP_REQ_SENT, Boolean.FALSE);
		assertFalse(legacy.retryRequest(new UnknownHostException("unresolved"), 1, context));
	}

	@Test
	public void ambiguousSocketFailureRequiresIdempotency() {
		SocketException reset = new SocketException("Connection reset");
		assertFalse(handler.retryRequest(reset, 1, context("POST", false)));
		assertTrue(handler.retryRequest(reset, 1, context("POST", true)));
	}

	private HttpContext context(String method, boolean idempotent) {
		HttpContext context = new BasicHttpContext();
		context.setAttribute(HttpCoreContext.HTTP_REQUEST, new BasicHttpRequest(method, "/"));
		context.setAttribute(HttpRetryContext.IDEMPOTENT, idempotent);
		context.setAttribute(HttpCoreContext.HTTP_REQ_SENT, Boolean.TRUE);
		return context;
	}
}
