package com.braintribe.transport.http;

import java.io.IOException;
import org.apache.http.HttpHost;
import org.apache.http.HttpRequest;
import org.apache.http.NoHttpResponseException;
import org.apache.http.client.methods.HttpRequestWrapper;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.pool.ConnPoolControl;
import org.apache.http.protocol.HttpContext;
import org.apache.http.protocol.HttpCoreContext;

import com.braintribe.logging.Logger;

/** Counts every no-response retry and permits it for an idempotent operation or before request transmission begins. */
public class IdempotentHttpRequestRetryHandler extends StaleAwareHttpRequestRetryHandler {
	private static final Logger logger = Logger.getLogger(IdempotentHttpRequestRetryHandler.class);
	public IdempotentHttpRequestRetryHandler(ConnPoolControl<?> connPoolControl, int retryCount) {
		super(connPoolControl, retryCount, true);
	}

	@Override
	public boolean retryRequest(IOException exception, int executionCount, HttpContext context) {
		HttpRequest request = (HttpRequest) context.getAttribute(HttpCoreContext.HTTP_REQUEST);
		if (request == null)
			return false;
		if (request instanceof HttpRequestWrapper)
			request = ((HttpRequestWrapper) request).getOriginal();
		if (request instanceof HttpUriRequest && ((HttpUriRequest) request).isAborted())
			return false;

		boolean idempotent = Boolean.TRUE.equals(context.getAttribute(HttpRetryContext.IDEMPOTENT));
		boolean transmissionNotStarted = HttpRetryContext.requestTransmissionNotStarted(context);
		if (!(exception instanceof NoHttpResponseException)) {
			if (!idempotent && !transmissionNotStarted)
				return false;
			return super.retryRequest(exception, executionCount, context);
		}

		boolean retry = (transmissionNotStarted || idempotent) && executionCount <= getRetryCount();
		HttpHost target = (HttpHost) context.getAttribute(HttpCoreContext.HTTP_TARGET_HOST);
		logger.warn("No HTTP response from " + target + " for " + request.getRequestLine().getMethod() + "; attempt=" + executionCount
				+ ", idempotent=" + idempotent + ", transmissionNotStarted=" + transmissionNotStarted + ", retry=" + retry
				+ ", detail=" + exception.getMessage());
		return retry;
	}
}
