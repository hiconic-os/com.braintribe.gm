package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.impl.node.FlowControlSignal;
import dev.hiconic.template.model.core.vd.WhileValue;

public class WhileValueEvaluator implements VdEvaluator<WhileValue, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, WhileValue loop) {
		ValueDescriptor conditionDescriptor = WhileValue.condition.property().getVdDirect(loop);
		Object condition = conditionDescriptor == null ? loop.getCondition() : conditionDescriptor;
		ValueDescriptor bodyDescriptor = WhileValue.body.property().getVdDirect(loop);
		Object body = bodyDescriptor == null ? loop.getBody() : bodyDescriptor;
		Object last = null;
		while (true) {
			Object test = TemplateValues.evaluate(context, condition);
			if (!(test instanceof Boolean value))
				return Maybe.empty(InvalidArgument.create("while condition is not boolean"));
			if (!value) return Maybe.complete(last);
			try {
				last = TemplateValues.evaluate(context, body);
			} catch (FlowControlSignal signal) {
				if (signal.kind() == FlowControlSignal.Kind.BREAK) return Maybe.complete(last);
				if (signal.kind() != FlowControlSignal.Kind.CONTINUE) throw signal;
			}
		}
	}
}
