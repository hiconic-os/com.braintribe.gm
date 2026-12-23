package com.braintribe.gm.service.commons.test;

import static org.junit.Assert.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.eval.EvalContext;
import com.braintribe.model.generic.eval.Evaluator;
import com.braintribe.model.processing.service.common.UnicastProcessor;
import com.braintribe.model.processing.service.commons.StandardServiceRequestContext;
import com.braintribe.model.service.api.*;
import com.braintribe.model.service.api.result.*;
import com.braintribe.processing.async.api.AsyncCallback;

public class LiveUnicastProcessorTest {
    private final AtomicReference<MulticastRequest> forwarded = new AtomicReference<>();
    private final InstanceId remote = InstanceId.of("remote", "application");
    private Maybe<?> invoke(boolean live, boolean asynchronous, boolean respond) {
        MulticastResponse response = MulticastResponse.T.create();
        if (respond) {
            ResponseEnvelope envelope = ResponseEnvelope.T.create(); envelope.setResult("ok");
            response.getResponses().put(remote, envelope);
        }
        Evaluator<ServiceRequest> evaluator = new Evaluator<ServiceRequest>() {
            @Override @SuppressWarnings("unchecked")
            public <T> EvalContext<T> eval(ServiceRequest request) {
                forwarded.set((MulticastRequest) request);
                return (EvalContext<T>) new EvalContext<MulticastResponse>() {
                    @Override public MulticastResponse get() { return response; }
                    @Override public void get(AsyncCallback<? super MulticastResponse> callback) { callback.onSuccess(response); }
                    @Override public Maybe<MulticastResponse> getReasoned() { return Maybe.complete(response); }
                };
            }
        };
        UnicastProcessor processor = new UnicastProcessor(); processor.setCurrentInstance(InstanceId.of("local", "application"));
        UnicastRequest request = UnicastRequest.T.create(); request.setAddressee(remote); request.setLiveOnly(live);
        request.setAsynchronous(asynchronous); request.setTimeout(1234L); request.setSessionId("caller-session");
        request.setServiceRequest(CompositeRequest.T.create());
        return processor.processReasoned(new StandardServiceRequestContext(evaluator), request);
    }
    @Test public void liveDeliveryPropagatesRequirementAndCallerSession() {
        assertEquals("ok", invoke(true, false, true).get());
        assertTrue(forwarded.get().getLiveOnly()); assertEquals("caller-session", forwarded.get().getSessionId());
        assertEquals(Long.valueOf(1234L), forwarded.get().getTimeout());
    }
    @Test public void legacyDeliveryKeepsPreviousDefaults() {
        assertEquals("ok", invoke(false, false, true).get());
        assertFalse(forwarded.get().getLiveOnly()); assertNull(forwarded.get().getSessionId());
        assertFalse(UnicastRequest.T.create().getLiveOnly()); assertFalse(MulticastRequest.T.create().getLiveOnly());
    }
    @Test public void missingLiveTargetIsReasonedFailure() {
        assertTrue(invoke(true, false, false).isUnsatisfied());
    }
    @Test(expected=IllegalStateException.class) public void legacyInvalidResponseCountRemainsException() {
        invoke(false, false, false);
    }
    @Test public void liveDeliveryIsIndependentOfAsynchronousMode() {
        assertTrue(invoke(true, true, false).isSatisfied());
        assertTrue(forwarded.get().getLiveOnly()); assertTrue(forwarded.get().getAsynchronous());
    }
}
