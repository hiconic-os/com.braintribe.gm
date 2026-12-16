package dev.hiconic.template.impl.vd;

import java.util.Collections;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.impl.node.FlowControlSignal;
import dev.hiconic.template.model.core.vd.RepeatValue;

public class RepeatValueEvaluator implements VdEvaluator<RepeatValue, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, RepeatValue loop) {
		ValueDescriptor countDescriptor = RepeatValue.count.property().getVdDirect(loop);
		Object countValue = TemplateValues.evaluate(context,
				countDescriptor == null ? loop.getCount() : countDescriptor);
		if (!(countValue instanceof Integer count))
			return Maybe.empty(InvalidArgument.create("repeat count is not an integer"));
		ValueDescriptor bodyDescriptor = RepeatValue.body.property().getVdDirect(loop);
		Object body = bodyDescriptor == null ? loop.getBody() : bodyDescriptor;
		Object last = null;
		for (int index = 0; index < count; index++) {
			try {
				if (loop.getIndexVariable() == null) {
					last = TemplateValues.evaluate(context, body);
				} else {
					int current = index;
					Object[] result = new Object[1];
					context.withSymbolVariables(Collections.singletonMap(loop.getIndexVariable(), current),
							() -> result[0] = TemplateValues.evaluate(context, body));
					last = result[0];
				}
			} catch (FlowControlSignal signal) {
				if (signal.kind() == FlowControlSignal.Kind.BREAK) break;
				if (signal.kind() != FlowControlSignal.Kind.CONTINUE) throw signal;
			}
		}
		return Maybe.complete(last);
	}
}
