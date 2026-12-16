package dev.hiconic.template.api;

import com.braintribe.gm.model.reason.Maybe;
import dev.hiconic.template.model.core.vd.MemberCall;

/** Runtime implementation receiving the concrete modeled invocation. */
@FunctionalInterface
public interface MemberFunctionExpert<C extends MemberCall> {
	Maybe<Object> evaluate(TemplateEvaluationContext context, C invocation);
}
