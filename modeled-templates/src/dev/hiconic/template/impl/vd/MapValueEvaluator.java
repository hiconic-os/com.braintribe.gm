package dev.hiconic.template.impl.vd;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.impl.node.FlowControlSignal;
import dev.hiconic.template.model.core.vd.MapValue;

public class MapValueEvaluator implements VdEvaluator<MapValue, List<Object>> {
	@Override
	public Maybe<List<Object>> transform(TemplateEvaluationContext context, MapValue map) {
		ValueDescriptor iterableDescriptor = MapValue.iterable.property().getVdDirect(map);
		Object source = TemplateValues.evaluate(context,
				iterableDescriptor == null ? map.getIterable() : iterableDescriptor);
		if (!(source instanceof Iterable<?> values))
			throw new IllegalArgumentException("map needs an iterable value");
		ValueDescriptor bodyDescriptor = MapValue.body.property().getVdDirect(map);
		Object body = bodyDescriptor == null ? map.getBody() : bodyDescriptor;
		List<Object> results = new ArrayList<>();
		for (Object value : values) {
			try {
				if (map.getMutable())
					context.withMutableSymbolVariables(Collections.singletonMap(map.getVariable(), value),
							() -> results.add(TemplateValues.evaluate(context, body)));
				else
					context.withSymbolVariables(Collections.singletonMap(map.getVariable(), value),
							() -> results.add(TemplateValues.evaluate(context, body)));
			} catch (FlowControlSignal signal) {
				if (signal.kind() == FlowControlSignal.Kind.BREAK) break;
				if (signal.kind() != FlowControlSignal.Kind.CONTINUE) throw signal;
			}
		}
		return Maybe.complete(results);
	}
}
