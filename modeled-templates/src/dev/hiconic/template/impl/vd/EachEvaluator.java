package dev.hiconic.template.impl.vd;

import java.util.LinkedHashMap;
import java.util.Map;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.impl.node.FlowControlSignal;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.vd.Each;

public class EachEvaluator implements VdEvaluator<Each, Unit> {
	@Override
	public Maybe<Unit> transform(TemplateEvaluationContext context, Each each) {
		ValueDescriptor iterableDescriptor = Each.iterable.property().getVdDirect(each);
		Object source = TemplateValues.evaluate(context,
				iterableDescriptor == null ? each.getIterable() : iterableDescriptor);
		Iterable<?> values;
		if (each.getValueVariable() != null && source instanceof Map<?, ?> map)
			values = map.entrySet();
		else if (each.getValueVariable() == null && source instanceof Iterable<?> iterable)
			values = iterable;
		else
			throw new IllegalArgumentException(each.getValueVariable() == null
					? "foreach needs an iterable value" : "Two foreach bindings require a map");
		ValueDescriptor bodyDescriptor = Each.body.property().getVdDirect(each);
		Object body = bodyDescriptor == null ? each.getBody() : bodyDescriptor;
		for (Object value : values) {
			try {
				Map<dev.hiconic.template.model.core.Symbol, Object> bindings = new LinkedHashMap<>();
				if (each.getValueVariable() != null) {
					Map.Entry<?, ?> entry = (Map.Entry<?, ?>) value;
					bindings.put(each.getVariable(), entry.getKey());
					bindings.put(each.getValueVariable(), entry.getValue());
				} else bindings.put(each.getVariable(), value);
				if (each.getMutable())
					context.withMutableSymbolVariables(bindings,
							() -> TemplateValues.evaluate(context, body));
				else
					context.withSymbolVariables(bindings,
							() -> TemplateValues.evaluate(context, body));
			} catch (FlowControlSignal signal) {
				if (signal.kind() == FlowControlSignal.Kind.BREAK) break;
				if (signal.kind() != FlowControlSignal.Kind.CONTINUE) throw signal;
			}
		}
		return Maybe.complete(Unit.T.create());
	}
}
