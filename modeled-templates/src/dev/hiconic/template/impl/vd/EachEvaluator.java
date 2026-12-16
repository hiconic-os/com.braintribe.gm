package dev.hiconic.template.impl.vd;

import java.util.Collections;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.impl.node.FlowControlSignal;
import dev.hiconic.template.model.core.vd.Each;

public class EachEvaluator implements VdEvaluator<Each, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, Each each) {
		ValueDescriptor iterableDescriptor = Each.iterable.property().getVdDirect(each);
		Object source = TemplateValues.evaluate(context,
				iterableDescriptor == null ? each.getIterable() : iterableDescriptor);
		if (!(source instanceof Iterable<?> values))
			throw new IllegalArgumentException("for-each needs an iterable value");
		ValueDescriptor bodyDescriptor = Each.body.property().getVdDirect(each);
		Object body = bodyDescriptor == null ? each.getBody() : bodyDescriptor;
		Object last = null;
		for (Object value : values) {
			try {
				Object[] result = new Object[1];
				if (each.getMutable())
					context.withMutableSymbolVariables(Collections.singletonMap(each.getVariable(), value),
							() -> result[0] = TemplateValues.evaluate(context, body));
				else
					context.withSymbolVariables(Collections.singletonMap(each.getVariable(), value),
							() -> result[0] = TemplateValues.evaluate(context, body));
				last = result[0];
			} catch (FlowControlSignal signal) {
				if (signal.kind() == FlowControlSignal.Kind.BREAK) break;
				if (signal.kind() != FlowControlSignal.Kind.CONTINUE) throw signal;
			}
		}
		return Maybe.complete(last);
	}
}
