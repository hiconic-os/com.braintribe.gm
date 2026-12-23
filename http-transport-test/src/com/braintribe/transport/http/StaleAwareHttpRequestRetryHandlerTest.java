package com.braintribe.transport.http;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.http.HttpClientConnection;
import org.apache.http.NoHttpResponseException;
import org.apache.http.impl.conn.ConnectionShutdownException;
import org.apache.http.message.BasicHttpRequest;
import org.apache.http.protocol.BasicHttpContext;
import org.apache.http.protocol.HttpContext;
import org.apache.http.protocol.HttpCoreContext;
import org.junit.Test;

public class StaleAwareHttpRequestRetryHandlerTest {

	@Test
	public void releasedConnectionDoesNotHideOriginalFailure() {
		AtomicInteger metricReads = new AtomicInteger();
		HttpContext context = context(false, metricReads);

		assertTrue(new StaleAwareHttpRequestRetryHandler(null).retryRequest(new NoHttpResponseException("no response"), 1, context));
		assertEquals(0, metricReads.get());
	}

	@Test
	public void releaseBetweenOpenCheckAndMetricsDoesNotHideOriginalFailure() {
		AtomicInteger metricReads = new AtomicInteger();
		HttpContext context = context(true, metricReads);

		assertTrue(new StaleAwareHttpRequestRetryHandler(null).retryRequest(new NoHttpResponseException("no response"), 1, context));
		assertEquals(1, metricReads.get());
	}

	private static HttpContext context(boolean open, AtomicInteger metricReads) {
		HttpClientConnection connection = (HttpClientConnection) Proxy.newProxyInstance(
				HttpClientConnection.class.getClassLoader(), new Class<?>[] { HttpClientConnection.class }, (proxy, method, args) -> {
					if (method.getName().equals("isOpen"))
						return open;
					if (method.getName().equals("getMetrics")) {
						metricReads.incrementAndGet();
						throw new ConnectionShutdownException();
					}
					throw new UnsupportedOperationException(method.getName());
				});
		HttpContext context = new BasicHttpContext();
		context.setAttribute(HttpCoreContext.HTTP_CONNECTION, connection);
		context.setAttribute(HttpCoreContext.HTTP_REQUEST, new BasicHttpRequest("GET", "/deadline"));
		context.setAttribute(HttpCoreContext.HTTP_REQ_SENT, Boolean.TRUE);
		return context;
	}
}
