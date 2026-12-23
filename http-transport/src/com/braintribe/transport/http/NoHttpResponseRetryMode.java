package com.braintribe.transport.http;

/** Policy applied when a server closes a connection without sending an HTTP response. */
public enum NoHttpResponseRetryMode {
	/** Preserve the historical stale-connection heuristic and retry behavior. */
	LEGACY,
	/** Retry requests known to be idempotent, counting every attempt. Requests proven not yet transmitted remain retryable. */
	IDEMPOTENT,
	/** Do not retry this exception after transmission may have begun. */
	NONE
}
